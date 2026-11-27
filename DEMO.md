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

Open a new browser window with the **Demo Infographic** ([`docs/infographic.html`](docs/infographic.html)), **Pitest** ([https://pitest.org](https://pitest.org/)), and **ArcMutate** ([https://www.arcmutate.com](https://www.arcmutate.com/)):

```bash
open -na "Google Chrome" --args --new-window \
  "/Users/apoulsen/Dev/pitest-mutation-demo/docs/infographic.html" \
  "https://pitest.org/" \
  "https://www.arcmutate.com/"
```

---

## Part 0: Opening Context — Why Does This Matter Right Now? (1 minute)

**DO:** Show [`docs/infographic.html`](docs/infographic.html) in your browser and step through **Slides 1, 2, and 3** using the Right Arrow key (`→`):

- **Slide 1 — Why Mutation Testing Matters Right Now:**
  - *"Before we jump into the code, why are we talking about mutation testing right now?"*
  - *"We're all using AI agents to write features and unit tests 10x faster. That's great for speed — but when the **same AI** writes both the production code and the unit test, who checks that the test actually works?"*
- **Slide 2 — Execution Is Not Verification (press `→`):**
  - *"Code coverage only tells us that a line of code **ran** during a test. It doesn't tell us whether the test actually checked the result."*
  - *"Mutation testing solves that problem by deliberately introducing small bugs into our code — flipping conditions, boundaries, and math — to prove our tests actually fail when the business logic breaks."*
- **Slide 3 — How Pitest Tests Your Tests (press `→`):**
  - *"Mutation testing closes that gap. Pitest automatically injects small bugs ('mutants') into our bytecode and runs our tests. If a test fails, the mutant is **Killed**. If all tests still pass, the mutant **Survived** — exposing a hole in our tests. Let's see this live in code."*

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
1. **Line 29 (`TollPricingService.java`) — Math flipped (`+` became `-`):**
   - *"On line 29, Pitest changed `+ $2.50` peak surcharge to `- $2.50` — giving peak-hour drivers a discount instead of a surcharge! Why did the test pass? Because the test only checked that the toll was 'greater than $10', instead of checking the exact price."*
2. **Line 36 (`TollPricingService.java`) — Discount added instead of subtracted (`-` became `+`):**
   - *"On line 36, Pitest changed `- discount` to `+ discount` — charging loyal drivers 15% extra! And every boundary (`7am`, `9am`, `20 trips`) is red because the tests only checked middle numbers like 8am and 25 trips."*
3. **Line 46 (`ProcessTollPaymentUseCase.java`) — Audit call deleted:**
   - *"In our use case, Pitest completely **deleted** the `$50` compliance audit call on line 46, and the tests still passed! Why? Because the test mocked the pricing service and only asserted `receipt != null`."*

---

## Part 3: The `mutation-testing` Agent Skill

> **Presenter Tip:** Start the agent prompt **first** (Step 4), and then walk through the skill files (Step 5) **while the agent is running in the background**. That way there is zero dead air while waiting for the AI!

---

### Step 4 — Kick off the skill first (15 seconds)

**DO:** Copy and paste this prompt into your AI agent (Antigravity / Claude Code) and hit Enter:

```text
Run mutation testing on :payment and kill any surviving mutants
```

*(If short on time, run on one class: `Run mutation testing on :payment TollPricingService and kill any surviving mutants`)*

**SAY:**
- *"I've just asked the agent to run our `mutation-testing` skill on `:payment` and kill the surviving mutants."*
- *"Because it runs Pitest multiple times and spawns a subagent, it takes about 2 minutes — so while it works in the background, let me show you how the skill is built and why we designed it this way."*

---

### Step 5 — Walk through `SKILL.md` top-to-bottom while it runs (2–3 minutes)

**DO:** Open [`.agents/skills/mutation-testing/SKILL.md`](.agents/skills/mutation-testing/SKILL.md) in your editor and simply scroll down from top to bottom as you talk through its steps:

#### 1. Skill Step 1 — Read the testing standards (`SKILL.md` line 13)
**SAY:**
- *"Let's walk straight down `SKILL.md` to see what the agent is doing right now."*
- *"In **Step 1**, before touching any test, it has to read [`docs/guidelines/testing-standards.md`](docs/guidelines/testing-standards.md)."*
- *"That's how it knows our two biggest house rules: never mock a domain service that holds decision logic (replace `@Mock TollPricingService` with the real service over mocked ports), and use `@ParameterizedTest` instead of copy-pasting test methods."*

---

#### 2. Skill Step 2 — Scope the run (`SKILL.md` line 17)
**SAY:**
- *"In **Step 2**, the skill tells the agent to **never** run Pitest across the whole repository."*
- *"Instead, it scopes the run to one module (`:payment`) and the specific target classes (`-PpitestTargetClasses`), so each Pitest run finishes in ~2 seconds."*

---

#### 3. Skill Step 3 — Verify a green, non-flaky baseline (`SKILL.md` line 23)
**SAY:**
- *"In **Step 3**, it runs [`scripts/baseline.sh`](.agents/skills/mutation-testing/scripts/baseline.sh), which executes the unit tests **twice** with `--rerun-tasks`."*
- *"Why twice? Because if an existing test is already failing or flaky, mutation testing results are meaningless. If either run fails, the skill stops immediately (`BLOCKED`) and forbids the agent from skipping tests just to get a score."*

---

#### 4. Skill Step 4 — Token-Friendly `.sh` Setup: Run Pitest & Parse `mutations.xml` (`SKILL.md` line 28)
*(Optional: click briefly on [`.agents/skills/mutation-testing/scripts/mutation-testing.sh`](.agents/skills/mutation-testing/scripts/mutation-testing.sh))*

**SAY:**
- *"In **Step 4**, it runs [`scripts/mutation-testing.sh`](.agents/skills/mutation-testing/scripts/mutation-testing.sh) — and notice why we use `.sh` scripts here: **it is deliberately set up to be token-friendly**."*
- *"If an AI agent reads Pitest's raw HTML reports or a massive `mutations.xml` file directly, it burns thousands of context-window tokens on killed mutants and HTML boilerplate."*
- *"Instead, `mutation-testing.sh` handles the Gradle flags deterministically, uses a tiny inline Python parser to strip out all the noise, prints **only** a one-line summary plus the `SURVIVED` and `NO_COVERAGE` mutants, and deletes `build/reports/pitest/` so the working tree stays clean."*

---

#### 5. Skill Step 5 — Explain and rank every survivor (`SKILL.md` line 34)
**SAY:**
- *"In **Step 5**, before writing any code, the agent has to read the source line for every survivor and state in **one sentence**: what changed, and **one concrete input with the wrong business output it allows**."*
- *"Then it ranks them by business blast radius: payment amounts and persistence first, validation boundaries next, logging last."*

---

#### 6. Skill Step 6 & 7 — Kill or Claim, and the "Judge" Subagent (`SKILL.md` lines 41–57)
*(Optional: click briefly on [`.agents/skills/mutation-testing/references/judge.md`](.agents/skills/mutation-testing/references/judge.md))*

**SAY:**
- *"In **Step 6**, for every real bug, the agent writes an outcome-focused unit test and re-runs `mutation-testing.sh` to confirm the mutant is killed."*
- *"But sometimes a mutant **cannot** be killed — what's called an **equivalent mutant** (where Pitest changes the bytecode, but the behavior is 100% identical)."*
- *"For example, imagine a standard loop:"*
  ```java
  // Original:
  for (int i = 0; i < 10; i++)

  // Pitest Mutant (< changed to !=):
  for (int i = 0; i != 10; i++)
  ```
  *"Because `i` starts at `0` and goes up by `1`, `i < 10` and `i != 10` do the exact same thing. No test input can ever tell them apart!"*
- *"We have one right here in [`TollPricingService.java` (lines 52–57)](packages/app/payment/app/src/main/java/com/transurban/demo/payment/domain/service/TollPricingService.java#L52-L57):"*
  ```java
  if (trimmed.startsWith("TU-")) {
    int dashIndex = trimmed.indexOf('-');
    if (dashIndex > 0) {          // <-- Pitest mutates '> 0' to '>= 0'
      return trimmed.substring(dashIndex + 1);
    }
  }
  ```
  *"Because we already checked `trimmed.startsWith("TU-")`, the dash `-` is **always at index 2**. It can never be `0`! So `> 0` and `>= 0` always do the exact same thing."*
- *"Here's the catch with AI: when an AI agent gets stuck on a hard mutant, it loves to lazily claim 'Oh, that's an equivalent mutant!' just to finish early."*
- *"So **Step 6 & 7** forbid the main agent from declaring a mutant equivalent on its own. It has to write a formal claim and spawn a **fresh Judge subagent** using [`references/judge.md`](.agents/skills/mutation-testing/references/judge.md)."*
- *"That Judge subagent gets a clean context window — none of the main agent's excuses — and its **only** job is to prove the main agent wrong by finding a test input that kills the mutant (`VERDICT: REJECTED`). Only if the Judge tries every boundary and confirms it's impossible does it return `VERDICT: STANDS`."*

---

#### 7. Skill Step 8 & 9 — Approval Gate, Formatting & Blind Spots (`SKILL.md` lines 58–76)
*(Optional: click briefly on [`.agents/skills/mutation-testing/references/gotchas.md`](.agents/skills/mutation-testing/references/gotchas.md))*

**SAY:**
- *"In **Step 8**, because Pitest can only exclude an entire method (not a single line), the skill tells the agent to leave verified equivalent mutants documented in the report rather than blinding Pitest to the whole method — and to never edit production code or Gradle exclusions without human approval."*
- *"In **Step 9**, it formats the tests with `spotlessApply`, prints a concise before/after table, and calls out **what even a 100% Pitest score cannot see** from [`references/gotchas.md`](.agents/skills/mutation-testing/references/gotchas.md):"*
  1. **Blind Spot 1 — Unreached caps (`Math.min`):**
     - *"On [`TollPricingService.java` line 35](packages/app/payment/app/src/main/java/com/transurban/demo/payment/domain/service/TollPricingService.java#L35), we cap the discount at `$10.00` (`Math.min(rawDiscountCents, 1000)`). Pitest does not mutate the constant `1000`. If every test discount is under `$10.00`, Pitest still gives 100% — so `gotchas.md` tells the agent to manually test a trip that exceeds the `$10.00` cap."*
  2. **Blind Spot 2 — Inside SQL queries, URLs, and String literals:**
     - *"Pitest replaces a returned `String` with `""`, but it never edits characters inside a SQL query (`WHERE status = 'ACTIVE'`) or HTTP header string."*

---

#### 8. Skill Gotchas Section (`SKILL.md` lines 78–90)
**SAY:**
- *"Finally, look at the **Gotchas** at the bottom of `SKILL.md` — this is what stops AI reward-hacking: never touch Pitest/JaCoCo exclusions, never narrow the target scope between runs, and treat `src/main/java` as strictly read-only."*

---

### Step 6 — Show the finished agent report & unit test changes (1–2 minutes)

**DO:**
1. First, look at the agent chat panel once it finishes its report.
2. Then open the Git diff (or click into [`TollPricingServiceTest.java`](packages/app/payment/app/src/test/java/com/transurban/demo/payment/domain/service/TollPricingServiceTest.java) and [`ProcessTollPaymentUseCaseTest.java`](packages/app/payment/app/src/test/java/com/transurban/demo/payment/application/usecase/ProcessTollPaymentUseCaseTest.java)) to show the audience the actual unit test changes:
   ```bash
   git --no-pager diff
   ```

**SAY:**
- *"1. First, look at the agent's final report:"*
  - *"Our Pitest score jumped from **55.6% (15/27)** to **96.3% (26/27)**."*
  - *"The 1 remaining survivor on `TollPricingService.java:54` was sent to the independent Judge subagent, which returned `VERDICT: STANDS` — and instead of excluding the whole method, the agent asks us if we want to accept that 1 standing claim."*
- *"2. Now let's look at the actual unit test changes the agent wrote:"*
  - *"In [`TollPricingServiceTest.java`](packages/app/payment/app/src/test/java/com/transurban/demo/payment/domain/service/TollPricingServiceTest.java), it replaced the loose `isGreaterThan` and `isBetween` checks with `@ParameterizedTest` (`@CsvSource`) asserting **exact dollar amounts** across every boundary: hours 6, 7, 9, and 10, trip counts 19 and 20, all vehicle classes, and a high-value trip that hits the `$10.00` discount cap."*
  - *"In [`ProcessTollPaymentUseCaseTest.java`](packages/app/payment/app/src/test/java/com/transurban/demo/payment/application/usecase/ProcessTollPaymentUseCaseTest.java), it removed `@Mock private TollPricingService`, wired up the **real** `TollPricingService` over the mocked ports, and verified that `PaymentAuditPort.recordHighValuePayment(...)` is called at `$50.00` and skipped at `$49.99`."*

---

## Part 4: Wrapping Up — Other Languages, CI Gates & How We Use It (1–2 minutes)

**DO:** Switch back to [`docs/infographic.html`](docs/infographic.html) in your browser and step through **Slides 5, 6, and 7** using the Right Arrow key (`→`):

- **Slide 5 — Mutation Testing Across Languages:**
  - *"Mutation testing isn't just for Java:"*
    - *"In **Java & Kotlin**, we use **Pitest** (and **ArcMutate**)."*
    - *"In **TypeScript & JavaScript** (like our AWS CDK infra, Node Lambdas, and React apps), the standard tool is **StrykerJS**."*
    - *"In **Python**, there is **mutmut**; in **Go**, **Gremlins**; and in **.NET**, **Stryker.NET** — and this exact same AI skill pattern works across all of them."*

- **Slide 6 — Fast CI Feedback Without Slowing Builds (press `→`):**
  - *"A common question is: 'Doesn't mutation testing slow down CI?' Only if you mutate the whole repo on every push — which you should **never** do."*
  - *"Instead, we keep `:pitest` separate from `./gradlew check` and only mutate **what changed in the PR** — using `-PpitestTargetClasses` or **ArcMutate's Git/PR plugin**, which mutates only the modified diff lines in a few seconds and posts inline PR comments."*

- **Slide 7 — How We Use It Day-to-Day (press `→`):**
  - *"1. **Locally with AI:** Right after an AI agent writes code or tests, run the `mutation-testing` skill on the classes you touched before opening a PR."*
  - *"2. **On High-Risk Code:** Skip DTOs and boilerplate — target money math, pricing rules, auth checks, and state transitions."*
  - *"3. **As a PR Gate:** Give reviewers and CI provable confidence that new tests actually catch bugs."*

- **Slide 8 — Questions & Contact (press `→`):**
  - *"Thanks everyone — happy to take any questions!"*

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
