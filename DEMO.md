# Presenter Runbook: Pitest Mutation Testing Tech Demo

This runbook walks through the three parts of the live demo:
- **Part A**: What mutation testing does
- **Part B**: The problem mutation testing solves (*"100% Line Coverage != Tested"*)
- **Part C**: Live-demoing the `mutation-testing` agent skill ([PR #1618](https://github.com/transurban/glide-integration-aws/pull/1618))

---

## Pre-Demo Checklist (30 seconds before going live)

Ensure you are on the `main` branch with a clean working tree:

```bash
cd /Users/apoulsen/Dev/pitest-mutation-demo
git checkout main
git reset --hard main
git clean -fd
```

---

## Part A & B: The Problem Mutation Testing Solves ("The Coverage Lie")

### 1. Show the Code Under Test
Open these two files side-by-side in VS Code:
- [`TollPricingService.java`](packages/app/payment/app/src/main/java/com/transurban/demo/payment/domain/service/TollPricingService.java) — Calculates toll amounts (vehicle class multiplier, `$2.50` peak surcharge from 7am–9am, `15%` frequent-driver discount for `>= 20` monthly trips capped at `$10.00`, and `TU-` tag normalization).
- [`ProcessTollPaymentUseCase.java`](packages/app/payment/app/src/main/java/com/transurban/demo/payment/application/usecase/ProcessTollPaymentUseCase.java) — Verifies the account is `ACTIVE`, normalizes the tag, calculates the toll, charges `PaymentGatewayPort`, and calls `PaymentAuditPort.recordHighValuePayment(...)` when the toll is `>= $50.00`.

### 2. Run the Test Suite & JaCoCo Coverage Gate
Run the standard Gradle check task (which enforces `coverageThreshold=1.00` — **100% line coverage per class**):

```bash
./gradlew :payment:check
open packages/app/payment/app/build/reports/jacoco/test/html/index.html
```

**Talking Points**:
- *"Every test passes. Our JaCoCo coverage gate is set to **100% line coverage** (`1.00`), and it passes."*
- *"Click into `TollPricingService` and `ProcessTollPaymentUseCase` in the JaCoCo HTML report — every single line is bright green (35/35 lines covered)."*
- *"In a typical CI pipeline or cursory PR review, this PR gets approved and merged. Line coverage proves every line was **executed** — it does **not** prove the tests will fail if the code is broken."*

### 3. Run Pitest & Show What Mutation Testing Does
Now run Pitest and open the Pitest HTML report right next to the JaCoCo report:

```bash
./gradlew :payment:pitest
open packages/app/payment/app/build/reports/pitest/index.html
```

**Talking Points (What Pitest Does)**:
- *"Pitest compiles the bytecode and automatically injects small, realistic faults called **mutants** into our production code in memory — flipping `>=` to `>`, replacing `+` with `-`, negating `if` conditions, and deleting `void` method calls — then runs the unit tests that cover that line against each mutant."*
- *"If a test fails, the mutant is **Killed** (green). If all tests still pass when the code is broken, the mutant **Survived** (red)."*

**Talking Points (Walk through the 12 Red Survivors in the HTML Report — 56% Score vs 100% Coverage)**:
1. **Peak Surcharge Subtracted Instead of Added (`TollPricingService.java:24`)**:
   - Pitest replaced `subtotalCents + PEAK_SURCHARGE_CENTS` with `-`.
   - Why did it survive? Look at [`TollPricingServiceTest.java`](packages/app/payment/app/src/test/java/com/transurban/demo/payment/domain/service/TollPricingServiceTest.java): for a `$15.00` Light Commercial vehicle in peak hour, the test only asserted `isGreaterThan("10.00")`. Even when `$2.50` is **subtracted** (`$12.50`), it's still `> $10.00`!
2. **Loyal Drivers Charged Extra Instead of Discounted (`TollPricingService.java:30`)**:
   - Pitest replaced `subtotalCents - cappedDiscountCents` with `+`.
   - Why did it survive? The test asserted `isBetween("15.00", "35.00")` on a `$30.00` toll. Charging `$34.50` (a 15% penalty!) still lands inside `15..35`!
3. **Every Boundary Off-By-One Survived (`TollPricingService.java:27, 37`)**:
   - `hourOfDay >= 7`, `hourOfDay <= 9`, and `monthlyTripCount >= 20` were only tested at interior values (`hour = 8`, `trips = 25`). Drivers at 7am, 9am, or on their 20th trip get silently mischarged.
4. **Compliance Audit Deleted + Mocked Domain Service Trap (`ProcessTollPaymentUseCase.java:40-41`)**:
   - Pitest **completely deleted** `paymentAuditPort.recordHighValuePayment(...)` (`VoidMethodCallMutator`) and flipped the `$50.00` threshold, and all tests passed!
   - Even worse, look at [`ProcessTollPaymentUseCaseTest.java`](packages/app/payment/app/src/test/java/com/transurban/demo/payment/application/usecase/ProcessTollPaymentUseCaseTest.java): it used `@Mock private TollPricingService` and `assertThat(receipt).isNotNull()`, stubbing away the domain decision logic instead of testing the real `TollPricingService` over mocked outbound ports.

---

## Part C: Demonstrating the `mutation-testing` Skill

### 1. Walkthrough of the Skill Structure
Open [`.agents/skills/mutation-testing/SKILL.md`](.agents/skills/mutation-testing/SKILL.md) briefly to show the audience how the skill is structured:
1. **Reads `docs/guidelines/testing-standards.md`** first (so generated tests use real domain services over mocked ports, `@ParameterizedTest`, and outcome assertions — not mutant-chasing slop).
2. **`scripts/baseline.sh`**: Runs the module's tests **twice** with `--rerun-tasks` to guarantee a green, non-flaky baseline before mutating.
3. **`scripts/mutation-testing.sh`**: Runs scoped Pitest (`-PpitestTargetClasses`), parses `mutations.xml` into a compact token-efficient survivor list, and cleans up `build/reports/pitest/` so the working tree stays clean.
4. **Explains & ranks every survivor** by business blast radius with a concrete `input → wrong output` example.
5. **Adversarial Equivalent-Mutant Judge ([`references/judge.md`](.agents/skills/mutation-testing/references/judge.md))**:
   - Notice line 44 of `TollPricingService.java`:
     ```java
     if (trimmed.startsWith("TU-")) {
       int dashIndex = trimmed.indexOf('-');
       if (dashIndex > 0) {
         return trimmed.substring(dashIndex + 1);
       }
     }
     ```
   - Pitest mutates `dashIndex > 0` to `dashIndex >= 0`. Because we are inside `trimmed.startsWith("TU-")`, `dashIndex` is **always `2`** — `dashIndex == 0` is mathematically impossible!
   - A lazy AI agent might declare *any* hard mutant "equivalent" to finish early. So Step 6 & 7 forbid the main agent from declaring equivalence: it must write a formal claim and spawn a **fresh subagent** with `references/judge.md` whose **only** goal is to reject the claim by finding a distinguishing input.
6. **Blind-Spot Callout ([`references/gotchas.md`](.agents/skills/mutation-testing/references/gotchas.md))**:
   - Even at 100% killed mutants, Pitest doesn't mutate constants inside `Math.min(rawDiscountCents, MAX_LOYALTY_DISCOUNT_CENTS)` unless a test reaches the `$10.00` cap, nor does it mutate inside SQL/string literals. Step 9 requires the agent to report what the score cannot see.

### 2. Run the Skill Live in the Agent

Paste one of these prompts into Antigravity / Claude Code:

#### Option 1: Full `:payment` module run (kills all 11 real bugs across both classes + spawns Judge subagent on the 1 equivalent mutant)
```text
Run mutation testing on :payment and kill any surviving mutants
```

#### Option 2: Fast single-class run (if short on time — targets `TollPricingService` only)
```text
Run mutation testing on :payment TollPricingService and kill any surviving mutants
```

### 3. What the Audience Will Watch Happen Live
1. **Step 1–3**: The agent reads `docs/guidelines/testing-standards.md` and runs `.agents/skills/mutation-testing/scripts/baseline.sh :payment` (2x green runs).
2. **Step 4**: The agent runs `.agents/skills/mutation-testing/scripts/mutation-testing.sh :payment "com.transurban.demo.payment.*"` and sees `15/27 killed (55.6%)` with 12 survivors.
3. **Step 5**: The agent ranks all 12 survivors by blast radius with concrete `input → wrong output` explanations.
4. **Step 6**:
   - Rewrites `TollPricingServiceTest` using `@ParameterizedTest` (`@CsvSource`) covering peak hour boundaries (`6, 7, 8, 9, 10`), loyalty threshold boundaries (`19, 20, 21`), vehicle classes, and high-value trips that hit and exceed the `$10.00` (`1000` cents) `Math.min` discount cap.
   - Rewrites `ProcessTollPaymentUseCaseTest` to replace `@Mock private TollPricingService` with the **real `TollPricingService`** over mocked `PaymentGatewayPort` and `PaymentAuditPort`, testing exact `$50.00` (`HIGH_VALUE_AUDIT_THRESHOLD`) and `< $50.00` audit port interactions.
   - Reruns `mutation-testing.sh` — **26/27 killed (96.3%)**, leaving only the 1 equivalent mutant at `TollPricingService.java:44`.
5. **Step 7 (The Judge Subagent)**:
   - Spawns a fresh subagent with `references/judge.md` to test the claim on `TollPricingService.java:44` (`dashIndex > 0` → `dashIndex >= 0`).
   - The Judge subagent confirms `dashIndex` is always `2` when `trimmed.startsWith("TU-")` is true and returns `VERDICT: STANDS`.
6. **Step 8 & 9**:
   - Runs `./gradlew :payment:spotlessApply` and outputs the concise Markdown table summarizing all 11 killed bugs, the 1 standing equivalent mutant claim, and the `gotchas.md` blind-spot note.

---

## Instant Fallback / Diff Against the `solution` Branch

If you want to show the final tests immediately during Q&A (or compare before/after):

```bash
# View the diff between the flawed starting tests and the completed solution
git diff main..solution

# Switch to the completed solution and run the Pitest script (shows 26/27 killed, 96.3%)
git checkout solution
.agents/skills/mutation-testing/scripts/mutation-testing.sh :payment "com.transurban.demo.payment.*"

# Reset back to main for the next demo
git checkout main
```
