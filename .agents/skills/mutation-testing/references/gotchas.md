# Gotchas — the ways Pitest results lie to you

## What Pitest mutates and what it misses

Pitest's default mutators (`DEFAULTS` in Pitest 1.30.2) rewrite conditional
boundaries (`>=` → `>`), negate conditionals (`==` → `!=`), flip math operators
(`+` → `-`), increment/decrement local variables, remove void method calls, and
replace return values (`true`, `false`, `0`, `""`, empty collections, `null`).

Two consequences for every report:

- **Constants that never bind are a blind spot.** A cap like `Math.min(raw, 500)`
  or a slice bound produces no killed mutant when every test input lands below
  the cap. When code enforces a limit or threshold, verify by hand that a test
  reaches the boundary and one unit past it.
- **String, SQL, and SOAP/JSON template literals are shallow.** `EmptyObjectReturnValsMutator`
  replaces a returned `String` with `""`, but Pitest does not mutate inside a
  SQL string, URI template, or header name literal. A 100% score on a SQL
  repository or REST adapter says nothing about whether a `WHERE` clause or query
  parameter name is right.

## Equivalent mutants

Some mutants change bytecode without changing observable behavior:

- `i < len` → `i != len` on an index loop that increments by 1 from 0.
- `ConditionalsBoundaryMutator` on a defensive `< 0` vs `<= 0` check when index
  `0` is unreachable (e.g. a delimiter suffix appears only after a non-empty
  prefix).
- `BooleanTrueReturnValsMutator` / `BooleanFalseReturnValsMutator` inside a
  stream filter or cache check where downstream code handles the unfiltered element
  identically.
- Java compiler synthetic bytecode on `record` classes, `switch` expressions, or
  Lombok-generated methods (Pitest 1.30.2 filters most `record` and enum `switch`
  mutants automatically, but complex pattern switches can still emit unreachable
  default branches).

The agent that ran Pitest never declares a mutant equivalent on its own:

1. Write a claim stating whether equivalence holds **in isolation** (no input to
   the method can distinguish mutant from original) or **in context** (only
   private callers exist and none can construct the distinguishing input).
   "Equivalent in context" is never valid on a `public` or package-private
   method — a unit test can call that method directly with the distinguishing
   input.
2. Hand the claim to a fresh subagent with [judge.md](judge.md).
3. Only if the judge returns `VERDICT: STANDS` do you ask the user whether to
   accept the survivor or exclude the method.

## Exclusions in Pitest

Pitest has no single-line exclusion comment. Any `@DoNotMutate` annotation or
`excludedMethods` configuration excludes the **entire method**, hiding every
other mutant in that method as well. Tell the user that before asking for
approval; usually leaving a judged equivalent survivor documented in the report
is safer than blinding Pitest to the whole method.

## Repository-specific traps (`glide-integration-aws`)

- **Mocked domain services hide survivors.** Per
  `docs/guidelines/testing-standards.md`, never mock a domain service that holds
  decision logic (`@Mock private SaveCardService`). Construct the real domain
  service over a mocked outbound port (`CcbPort`, `PaymentGatewayPort`) so unit
  tests exercise the actual decision branches.
- **Generated classes and `*Config` are excluded by default.** When running
  module-wide (`:pitest` without `-PpitestTargetClasses`), `tu-java-base.gradle.kts`
  converts `jacocoExclusionPatterns` into Pitest `excludedClasses` (`*.App*`,
  `*ApiUti*`, `*.infrastructure.*model.*`, `*.generated.*`, `*.beans.*`, `*.config.*`,
  plus service WSDL client packages), while keeping handwritten domain models
  (`*.domain.model.*`) eligible for mutation. Passing `-PpitestTargetClasses`
  bypasses the default exclusions so explicit target globs always take precedence.
  Never add business, use-case, domain, mapper, or adapter classes to
  `jacocoExclusionPatterns` or `excludedClasses`.
- **Timeouts scored as kills.** Pitest counts a timed-out mutant as detected. If
  trivial mutations time out, check for accidental network retries, WireMock
  timeouts, or thread contention in the unit test before trusting the kill count.
