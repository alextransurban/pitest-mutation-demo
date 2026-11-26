# Live Demo Script: Mutation Testing with Pitest

This guide is designed so you can glance at it while presenting. Every step has:
- **RUN / DO**: What to type or click.
- **SAY**: Plain-English talking points you can read out loud.

---

## Before You Start (Do this before sharing your screen)

Reset the repo so everything starts clean:

```bash
cd /Users/apoulsen/Dev/pitest-mutation-demo
git checkout main
git reset --hard main
git clean -fd
```

Open these 2 files in your editor so their tabs are ready:
1. [`TollPricingService.java`](packages/app/payment/app/src/main/java/com/transurban/demo/payment/domain/service/TollPricingService.java)
2. [`ProcessTollPaymentUseCase.java`](packages/app/payment/app/src/main/java/com/transurban/demo/payment/application/usecase/ProcessTollPaymentUseCase.java)

---

## Part 1: The Problem ("100% Coverage Can Lie")

### Step 1 — Show the code (30 seconds)

**DO:** Click on [`TollPricingService.java`](packages/app/payment/app/src/main/java/com/transurban/demo/payment/domain/service/TollPricingService.java).

**SAY:**
- *"Here is a simple toll pricing service."*
- *"It takes a base toll, multiplies it by the vehicle type, adds a **$2.50** surcharge during morning peak hours (7am to 9am), and gives a **15% loyalty discount** once a driver hits 20 trips in a month (capped at **$10.00**)."*
- *"We also have [`ProcessTollPaymentUseCase.java`](packages/app/payment/app/src/main/java/com/transurban/demo/payment/application/usecase/ProcessTollPaymentUseCase.java), which charges the customer's account and logs a compliance audit whenever a payment is **$50.00 or more**."*

---

### Step 2 — Show 100% test coverage (1 minute)

**RUN:**
```bash
./gradlew :payment:check
open packages/app/payment/app/build/reports/jacoco/test/html/index.html
```

**DO:** In the browser, click through to `TollPricingService` in the JaCoCo report so the audience sees all green lines.

**SAY:**
- *"Our unit tests pass, and our coverage check requires **100% line coverage**."*
- *"Look at the coverage report: every single line of code is bright green — 100% covered."*
- *"Normally, we'd feel great about this PR and merge it."*
- *"But line coverage only proves that a test **ran** the line. It does **not** prove the test actually checked the result."*

---

## Part 2: What Mutation Testing Does (Pitest)

### Step 3 — Run Pitest and open the report (2 minutes)

**RUN:**
```bash
./gradlew :payment:pitest
open packages/app/payment/app/build/reports/pitest/index.html
```

**DO:** In the browser, click into `TollPricingService.java` and `ProcessTollPaymentUseCase.java`. Keep the red lines visible on screen.

**SAY (What mutation testing is):**
- *"So how do we test our tests? That's what **mutation testing** does."*
- *"Pitest automatically makes small, temporary bugs in our code — called **mutants**. For example, it flips a `+` to a `-`, changes `>=` to `>`, or deletes a method call."*
- *"Then it runs our unit tests against each broken version."*
- *"If a unit test fails, the mutant is **Killed** (green). That's good — our test caught the bug."*
- *"If all unit tests still pass even when the code is broken, the mutant **Survived** (red). Every red line here is a real bug that our '100%-covered' tests completely missed."*

**SAY (Point to 3 easy examples in the red report):**
1. **Line 24 (`TollPricingService.java`) — Math flipped (`+` became `-`):**
   - *"On line 24, Pitest changed `+ $2.50` peak surcharge to `- $2.50` — giving peak-hour drivers a discount instead of a surcharge! Why did the test pass? Because the test only checked that the toll was 'greater than $10', instead of checking the exact price."*
2. **Line 30 (`TollPricingService.java`) — Discount added instead of subtracted (`-` became `+`):**
   - *"On line 30, Pitest changed `- discount` to `+ discount` — charging loyal drivers 15% extra! And every boundary (`7am`, `9am`, `20 trips`) is red because the tests only checked middle numbers like 8am and 25 trips."*
3. **Line 41 (`ProcessTollPaymentUseCase.java`) — Audit call deleted:**
   - *"In our use case, Pitest completely **deleted** the `$50` compliance audit call on line 41, and the tests still passed! Why? Because the test mocked the pricing service and only asserted `receipt != null`."*

---

## Part 3: The `mutation-testing` Agent Skill

### Step 4 — Explain why we built a skill (1 minute)

**DO:** Open [`.agents/skills/mutation-testing/SKILL.md`](.agents/skills/mutation-testing/SKILL.md) in your editor.

**SAY:**
- *"Running Pitest is great, but fixing surviving mutants by hand takes time — and if you just tell an AI agent 'get 100% mutation score', it might cheat by excluding classes or writing useless tests."*
- *"So we built a `mutation-testing` skill with guardrails:"*
  1. *"First, it reads our **testing standards** so it writes clean `@ParameterizedTest`s and uses real domain services instead of mocking them."*
  2. *"Second, it runs our `baseline.sh` and `mutation-testing.sh` helper scripts to find all surviving mutants and rank them by business risk."*
  3. *"Third, sometimes a mutant **cannot** be killed — what's called an **equivalent mutant** (where Pitest changes the code, but the behavior is 100% identical)."*

#### Quick Example: What is an Equivalent Mutant?

**SAY:**
- *"What does an equivalent mutant look like? Imagine a standard loop:"*
  ```java
  // Original:
  for (int i = 0; i < 10; i++)

  // Pitest Mutant (< changed to !=):
  for (int i = 0; i != 10; i++)
  ```
- *"Because `i` starts at `0` and goes up by `1`, `i < 10` and `i != 10` do the exact same thing. No test input can ever make them behave differently!"*
- *"We have one right here in [`TollPricingService.java` (line 42–46)](packages/app/payment/app/src/main/java/com/transurban/demo/payment/domain/service/TollPricingService.java#L42-L46):"*
  ```java
  if (trimmed.startsWith("TU-")) {
    int dashIndex = trimmed.indexOf('-');
    if (dashIndex > 0) {          // <-- Pitest mutates '> 0' to '>= 0'
      return trimmed.substring(dashIndex + 1);
    }
  }
  ```
- *"Because we already checked `trimmed.startsWith("TU-")`, the dash `-` is **always at index 2**. It can never be `0`! So `dashIndex > 0` and `dashIndex >= 0` always return `true`."*
- *"Why does this matter for AI? A lazy AI agent will claim any hard mutant is 'equivalent' just to finish early. So our skill forbids the main agent from deciding that — it has to spawn a **fresh Judge subagent** whose only job is to try to prove the main agent wrong."*

---

### Step 5 — Run the skill live (2–3 minutes)

**DO:** Copy and paste this prompt into your AI agent (Antigravity / Claude Code):

```text
Run mutation testing on :payment and kill any surviving mutants
```

*(Tip: If you are short on time, you can scope it to just one class: `Run mutation testing on :payment TollPricingService and kill any surviving mutants`)*

**SAY (while the agent works):**
- *"Watch what the agent is doing step-by-step:"*
  - *"1. It runs `baseline.sh` twice to make sure existing tests pass and aren't flaky."*
  - *"2. It runs `mutation-testing.sh` and finds the 12 surviving mutants."*
  - *"3. It rewrites `TollPricingServiceTest` using `@ParameterizedTest` to check exact prices and every boundary (hours 6, 7, 9, 10, trip counts 19 and 20, and the $10 cap)."*
  - *"4. In `ProcessTollPaymentUseCaseTest`, it removes the bad `@Mock TollPricingService`, uses the real pricing service, and verifies the $50 audit call."*
  - *"5. Notice 1 mutant is still left on line 44 (`dashIndex > 0` changed to `dashIndex >= 0`). Because that code is inside `if (trimmed.startsWith("TU-"))`, the dash is always at index 2 — it can never be 0! Watch the agent spawn a fresh **Judge subagent** to verify that claim."*

---

## Backup Plan (If live Wi-Fi or AI is slow)

If anything goes wrong live, you have the finished result saved on the `solution` branch. Just run:

```bash
# 1. Show the exact test changes the skill makes
git --no-pager diff main..solution

# 2. Switch to the solution branch and run Pitest (shows 26/27 killed = 96.3%)
git checkout solution
.agents/skills/mutation-testing/scripts/mutation-testing.sh :payment "com.transurban.demo.payment.*"
```
