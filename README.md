# Pitest Mutation Testing Demo (`:payment`)

A standalone Spring Boot + Gradle repository built to demonstrate:

1. **What mutation testing does**: How [Pitest](https://pitest.org/) injects bytecode mutations (conditional boundaries, maths operators, negated conditions, removed void calls, and return values) and runs unit tests against each mutant.
2. **The problem mutation testing solves ("The Coverage Lie")**: The starting test suite passes with **100% JaCoCo line coverage**, yet leaves critical pricing boundaries, discount caps, and high-value payment audits completely unprotected.
3. **The `mutation-testing` Agent Skill**: Located at [`.agents/skills/mutation-testing/SKILL.md`](.agents/skills/mutation-testing/SKILL.md) (and symlinked under `.claude/skills/mutation-testing`), automating baseline flake checks, scoped Pitest runs, business-impact triage, outcome-focused test generation, and adversarial equivalent-mutant judging in a fresh subagent.

See **[`DEMO.md`](DEMO.md)** for the full step-by-step presenter runbook, talking points, CLI commands, and live agent prompts.

---

## Quick Start

### 1. Run Unit Tests & Verify 100% JaCoCo Line Coverage

```bash
./gradlew :payment:check
open packages/app/payment/app/build/reports/jacoco/test/html/index.html
```

### 2. Run Pitest & Inspect Surviving Mutants

```bash
# Run via Gradle directly (generates HTML + XML reports)
./gradlew :payment:pitest
open packages/app/payment/app/build/reports/pitest/index.html

# Or run via the skill's helper script
.agents/skills/mutation-testing/scripts/mutation-testing.sh :payment "com.transurban.demo.payment.*" --keep-reports
```

### 3. Run the `mutation-testing` Skill in an Agent Session

Open this repository in Antigravity or Claude Code and prompt:

- *"Run mutation testing on `:payment` `TollPricingService` and kill any surviving mutants"*
- *"Run mutation testing on `:payment` `ProcessTollPaymentUseCase` and kill any surviving mutants"*
- *"Run mutation testing on `:payment` and kill any surviving mutants"*

### 4. Compare or Jump to the Completed `solution` Branch

```bash
# Diff the starting weak tests against the post-skill solution tests
git diff main..solution

# Switch to the completed solution branch
git checkout solution

# Reset back to the starting demo state
git checkout main
```
