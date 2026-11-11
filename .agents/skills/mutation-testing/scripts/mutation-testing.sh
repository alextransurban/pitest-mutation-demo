#!/usr/bin/env bash
# mutation-testing.sh — Run Pitest on a Gradle module (optionally scoped to class/test globs) and print survivors.
# Usage: .agents/skills/mutation-testing/scripts/mutation-testing.sh <gradle-module> [target-classes-glob] [target-tests-glob] [--keep-reports]
set -euo pipefail

KEEP_REPORTS=0
POSITIONAL=()

for arg in "$@"; do
  case "$arg" in
    --keep-reports) KEEP_REPORTS=1 ;;
    -h|--help)
      sed -n '2,3p' "$0"
      exit 0
      ;;
    *) POSITIONAL+=("$arg") ;;
  esac
done

[[ "${#POSITIONAL[@]}" -ge 1 ]] && [[ "${#POSITIONAL[@]}" -le 3 ]] || {
  echo "usage: $0 <gradle-module> [target-classes-glob] [target-tests-glob] [--keep-reports]" >&2
  exit 2
}

MODULE="${POSITIONAL[0]}"
TARGET_CLASSES="${POSITIONAL[1]:-}"
TARGET_TESTS="${POSITIONAL[2]:-}"

[[ "$MODULE" == :* ]] || MODULE=":$MODULE"

if [[ "$MODULE" == :shared:* ]]; then
  SUBPROJECT="${MODULE#:shared:}"
  MODULE_DIR="shared/app/${SUBPROJECT}"
else
  SUBPROJECT="${MODULE#:}"
  MODULE_DIR="packages/app/${SUBPROJECT}/app"
fi

[[ -d "$MODULE_DIR" ]] || {
  echo "error: module directory '${MODULE_DIR}' not found for Gradle module '${MODULE}'" >&2
  exit 1
}

REPORT_DIR="${MODULE_DIR}/build/reports/pitest"
rm -rf "$REPORT_DIR"

GRADLE_ARGS=("${MODULE}:pitest" "--rerun")
if [[ -n "$TARGET_CLASSES" ]]; then
  GRADLE_ARGS+=("-PpitestTargetClasses=${TARGET_CLASSES}")
fi
if [[ -n "$TARGET_TESTS" ]]; then
  GRADLE_ARGS+=("-PpitestTargetTests=${TARGET_TESTS}")
fi

echo "+ ./gradlew ${GRADLE_ARGS[*]}"
./gradlew "${GRADLE_ARGS[@]}"

MUTATIONS_XML="${REPORT_DIR}/mutations.xml"
if [[ ! -f "$MUTATIONS_XML" ]]; then
  echo "No mutations generated (0 mutable classes matched in ${MODULE})."
  exit 0
fi

python3 - "$MUTATIONS_XML" "$REPORT_DIR" <<'PY'
import sys
import xml.etree.ElementTree as ET

xml_path = sys.argv[1]
report_dir = sys.argv[2]
tree = ET.parse(xml_path)
root = tree.getroot()

ERROR_STATUSES = {"RUN_ERROR", "MEMORY_ERROR", "NON_VIABLE"}
DETECTED_STATUSES = {"KILLED", "TIMED_OUT", "EQUIVALENT"}

counts = {}
survivors = []
blocked = []
killed = 0
covered = 0
total = 0

for m in root.findall("mutation"):
    total += 1
    status = m.attrib.get("status", "UNKNOWN")
    counts[status] = counts.get(status, 0) + 1
    cls = (m.findtext("mutatedClass") or "").strip()
    method = (m.findtext("mutatedMethod") or "").strip()
    src = (m.findtext("sourceFile") or "").strip()
    line = (m.findtext("lineNumber") or "").strip()
    mutator = (m.findtext("mutator") or "").strip().split(".")[-1]
    desc = (m.findtext("description") or "").strip()
    record = (status, f"{src}:{line}", f"{cls}#{method}", mutator, desc)

    if status in ERROR_STATUSES:
        blocked.append(record)
        continue
    if status != "NO_COVERAGE":
        covered += 1
    if status in DETECTED_STATUSES:
        killed += 1
    else:
        survivors.append(record)

score = (killed * 100.0 / total) if total else 100.0
strength = (killed * 100.0 / covered) if covered else 100.0

print("================================================================================")
print(f"PITEST SUMMARY: {killed}/{total} killed ({score:.1f}% mutation score, {strength:.1f}% test strength)")
print("Counts by status:", ", ".join(f"{k}={v}" for k, v in sorted(counts.items())))
print("================================================================================")

if blocked:
    print(f"BLOCKED: Pitest encountered {len(blocked)} execution error(s) (reports retained in {report_dir}):")
    for status, loc, target, mutator, desc in blocked:
        print(f"  - [{status}] {loc} | {target} | {mutator} | {desc}")
    if survivors:
        print(f"SURVIVING / UNCOVERED MUTANTS ({len(survivors)}):")
        for status, loc, target, mutator, desc in survivors:
            print(f"  - [{status}] {loc} | {target} | {mutator} | {desc}")
    sys.exit(1)

if survivors:
    print(f"SURVIVING / UNCOVERED MUTANTS ({len(survivors)}):")
    for status, loc, target, mutator, desc in survivors:
        print(f"  - [{status}] {loc} | {target} | {mutator} | {desc}")
else:
    print("All generated mutants were killed.")
PY

if [[ "$KEEP_REPORTS" -eq 0 ]]; then
  rm -rf "$REPORT_DIR"
  echo "+ Cleaned ${REPORT_DIR} (pass --keep-reports to retain HTML/XML on disk)"
else
  echo "+ Retained reports in ${REPORT_DIR}"
fi
