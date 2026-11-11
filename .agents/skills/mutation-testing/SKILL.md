---
name: mutation-testing
description: "Run Pitest mutation testing and kill surviving mutants. Use when asked to run mutation testing, check mutation score, find surviving mutants, verify whether unit tests catch bugs, or audit AI-written tests in a Java service or shared module. Runs the Gradle pitest task scoped to a module or class, explains every surviving mutant with a concrete input, writes outcome-focused JUnit tests to kill survivors, judges equivalent-mutant claims in a fresh subagent, and never alters production code or exclusions without approval."
---

# Mutation testing with Pitest

Line coverage proves code was executed; Pitest proves the unit tests fail when
that code is broken. Every surviving mutant is a bug the test suite let through.

## Steps

1. **Read the testing standards.** Read `docs/guidelines/testing-standards.md`
   before inspecting or writing any test. Done when you know the layer rules
   (real domain services over mocked outbound ports, `@ParameterizedTest` for
   data variations, `Header` constants).
2. **Scope the first run.** Pick one Gradle module (`:payment`, `:retail`,
   `:enforcement`, `:arrangement`, `:vehicle`, or `:shared:<lib>`) and one
   business-critical class or package glob (`pitestTargetClasses`) — money math,
   scope/auth checks, state transitions, or the classes changed on the current
   branch. Never start with a whole-repo `./gradlew pitest` run. Done when you
   can state the module and `pitestTargetClasses` glob and why.
3. **Verify a green, non-flaky baseline.** Run
   `.agents/skills/mutation-testing/scripts/baseline.sh <gradle-module> [test-pattern]`.
   If either run fails, stop and report `BLOCKED` (or quarantine a proven flaky
   test with a comment). Never exclude a failing test to get a score. Done when
   the script prints `PASS`.
4. **Run Pitest.** Run
   `.agents/skills/mutation-testing/scripts/mutation-testing.sh <gradle-module> <target-classes-glob> [target-tests-glob]`.
   The script runs `./gradlew <module>:pitest --rerun`, parses `mutations.xml`,
   prints every `SURVIVED` and `NO_COVERAGE` mutant, and deletes
   `build/reports/pitest/` so the working tree stays clean. Done when the summary
   and survivor list are printed.
5. **Explain and rank every survivor.** For each surviving or uncovered mutant,
   read the source line and state in one sentence what changed and one concrete
   input with the wrong output it allows (for example: "line 108 `<` became
   `<=`: an empty profile segment returns `application-.yml` instead of falling
   back to `application.yml`"). Rank survivors by blast radius: payment amounts
   and persistence first, auth/validation boundaries next, logging last. Done
   when every survivor has a one-sentence concrete impact.
6. **Kill or claim.** For each killable survivor, add or extend a unit test in
   `src/test/java` that asserts a business outcome and rerun
   `.agents/skills/mutation-testing/scripts/mutation-testing.sh <gradle-module> <target-classes-glob>`
   to confirm the mutant is killed. For a survivor you believe cannot be killed,
   never call it equivalent yourself — read
   [references/gotchas.md](references/gotchas.md) and write a claim stating why
   no input can distinguish mutant from original (in isolation, or in context
   for a `private` method only). Done when every survivor is either killed on
   rerun or written as a claim.
7. **Judge each claim in a fresh subagent.** Spawn one subagent per claim with
   its own clean context. Pass [references/judge.md](references/judge.md)
   verbatim plus only the file path, original line, containing method, mutant
   description, claim, and `./gradlew <module>:test --tests <TestClass>` command.
   If the judge returns `VERDICT: REJECTED`, keep its test and rerun
   `scripts/mutation-testing.sh` to confirm the kill. If it returns
   `VERDICT: STANDS`, mark the survivor `judged: no distinguishing input found`.
   Done when every claim has a judge verdict.
8. **Stop for approval before any exclusion.** List every standing claim with its
   judge verdict. Because Pitest can only exclude an entire method, recommend
   accepting judged equivalent survivors in the report rather than blinding
   Pitest to the method; never edit production code or build exclusions without
   an explicit yes from the user. Done when the user decides or the standing
   claims are recorded as open decisions.
9. **Format and report, result first.** Run `./gradlew <module>:spotlessApply`
   if you touched any test file, then report in at most 200 words:
   - One line: `Pitest score: <killed>/<total> (<score>%, <strength>% test strength) — <N> killed, <M> standing claims`.
   - A Markdown table with one row per original survivor: `File:Line` ·
     `Concrete input → wrong output` · `Status` (**Killed** by `<testMethod>` or
     **Standing claim** with judge summary).
   - One sentence on what the score cannot see (missing unimplemented rules or
     SQL/string literal contents per
     [references/gotchas.md](references/gotchas.md)).
   - One sentence listing every file added or modified and confirming
     `build/reports/pitest/` was cleaned.
   Done when the report is delivered and `git status` shows only the intended
   test changes.

## Gotchas

- **Never change Pitest or JaCoCo exclusions to raise the score.** Adding
  classes to `jacocoExclusionPatterns` or `excludedClasses`, disabling mutators,
  or skipping tests is score-gaming and always forbidden.
- **Tests must assert business outcomes, not mutant internals.** If you cannot
  state in one sentence what user or contract behavior the test protects, delete
  the test.
- **Scope may widen between runs, never narrow.** Re-scoping
  `-PpitestTargetClasses` away from hard survivors hides bugs.
- **Production source is read-only.** If killing a mutant requires changing
  production code (dead branch, unvalidated state, unreachable guard), report it
  as a code finding rather than editing `src/main/java`.

Last verified: 2026-11-10 with Pitest 1.30.2 and `info.solidsoft.pitest` 1.19.0 on `:shared:utils` and `:vehicle`.
