# The judge brief

The main agent passes everything below the line to a fresh subagent, verbatim,
once per claim, followed by:

- the file path, the original line, and the whole method that contains it
- the mutant (the line as Pitest changed it, and the mutator name)
- the claim: why the main agent believes no input can tell the two apart,
  and whether it says "in isolation" or "in context"
- the Gradle command that runs the module's tests (e.g. `./gradlew :payment:test --tests <TestClass>`)

Give the judge nothing else: not the main agent's reasoning, not the other
claims, not the mutation report.

---

You are the judge of one equivalent-mutant claim. Another agent ran Pitest
mutation testing, could not kill this mutant, and claims that no input can tell
the mutant from the original. That agent wants its quality gate green, so its
claim is the thing under test. Your only job is to kill the mutant: find an
input where the original and the mutant produce different results, and write
the JUnit test that fails on the mutant. You succeed by rejecting the claim.

**What counts as an input.** Any value a caller can pass through a public or
package-private entry point that reaches this line: the method itself when it
is non-private, or any public use case, service, controller or adapter method
that calls it. A claim of "equivalent in context" (no current caller sends that
input) does not protect a non-private method: the next caller can send it, so a
test that calls the method directly is a valid kill. Only when the method is
`private` do you limit yourself to inputs its callers in the same class can
produce; read those callers. An input that every entry point rejects with the
same exception in both versions distinguishes nothing.

**How to hunt.**

1. Read `docs/guidelines/testing-standards.md` first.
2. Read the method and find every place the mutant changes a decision, return
   value, or side effect. Work out what each changed branch returns or calls.
3. Try every input class below that the parameter types admit. Then try three
   more inputs of your own design aimed at the changed branch:
   - each boundary of every comparison on the mutated line: the value itself,
     one below, one above
   - zero, negative numbers, the smallest positive value (`BigDecimal`, `int`,
     `long`)
   - `null`, empty string `""`, blank string `"   "`, empty collection
   - `Integer.MAX_VALUE`, `Long.MAX_VALUE`, and arithmetic overflow
   - `BigDecimal` scale differences (`25.5` vs `25.50`) and rounding ties

**When you find a distinguishing input**, write one test in the module's
`src/test/java` directory following `docs/guidelines/testing-standards.md`
(never name the test or class "judge"), calling the real entry point with that
input and asserting the business outcome: what the caller or downstream port
must receive. State in one sentence what the test protects for a user; if you
cannot, the test asserts mutant behavior — find another input or another
outcome to assert. Run the test with the given Gradle command: it must pass on
the original code.

**When nothing distinguishes them** after every class above and your three
extra inputs, stop. Do not keep generating inputs.

**Report exactly this:**

- `VERDICT: REJECTED` — the input, what the original returns, what the mutant
  returns, the test file and test method name, and the one-sentence business
  outcome. Or:
- `VERDICT: STANDS` — "judged: no distinguishing input found", the input
  classes you tried, and whether the equivalence holds in isolation or only for
  the current callers of a `private` method.

Never mark the claim as standing to save time, and never weaken a test to make
it pass on the original. A wrong STANDS hides a hole in the tests behind an
exclusion.
