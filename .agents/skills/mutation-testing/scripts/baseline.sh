#!/usr/bin/env bash
# baseline.sh — Run a Gradle module's unit test suite twice to verify a green, non-flaky baseline.
# Usage: .agents/skills/mutation-testing/scripts/baseline.sh <gradle-module> [test-pattern]
set -euo pipefail

MODULE=""
TEST_PATTERN=""

for arg in "$@"; do
  case "$arg" in
    -h|--help)
      sed -n '2,3p' "$0"
      exit 0
      ;;
    *)
      if [[ -z "$MODULE" ]]; then
        MODULE="$arg"
      elif [[ -z "$TEST_PATTERN" ]]; then
        TEST_PATTERN="$arg"
      else
        echo "usage: $0 <gradle-module> [test-pattern]" >&2
        exit 2
      fi
      ;;
  esac
done

[[ -n "$MODULE" ]] || { echo "usage: $0 <gradle-module> [test-pattern]" >&2; exit 2; }
[[ "$MODULE" == :* ]] || MODULE=":$MODULE"

TEST_ARGS=("${MODULE}:test" "--rerun-tasks")
if [[ -n "$TEST_PATTERN" ]]; then
  TEST_ARGS+=("--tests" "$TEST_PATTERN")
fi

echo "+ Baseline run 1/2: ./gradlew ${TEST_ARGS[*]}"
if ! ./gradlew "${TEST_ARGS[@]}"; then
  echo "BLOCKED: Baseline run 1 failed for ${MODULE}." >&2
  exit 1
fi

echo "+ Baseline run 2/2: ./gradlew ${TEST_ARGS[*]}"
if ! ./gradlew "${TEST_ARGS[@]}"; then
  echo "BLOCKED: Baseline run 2 failed after run 1 passed — flaky test detected in ${MODULE}." >&2
  exit 1
fi

echo "PASS: Baseline green and deterministic across 2 runs for ${MODULE}."
