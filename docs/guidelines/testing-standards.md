# Testing Standards

## Overview

This document defines the unit testing standards for the service, focusing on high-confidence behavioral tests that support hexagonal architecture and domain-driven design.

## Coverage vs. Behavioral Confidence

- **JaCoCo Line Coverage (`coverageThreshold=1.00`)**: Proves lines of code were executed during the test run.
- **Pitest Mutation Testing (`:payment:pitest`)**: Proves tests actually fail when business rules, boundaries, maths operations, or side effects are broken.

## Layer Rules

### 1. Domain Service Layer (`domain.service.*`)

- Test all business rules, pricing formulas, and boundary conditions (`<`, `<=`, `>=`, `>`).
- When code enforces a cap or threshold (e.g., `rawDiscount.min(MAX_LOYALTY_DISCOUNT)`), test inputs **below**, **at**, and **above** the cap.
- Assert exact domain outcomes (e.g., `assertThat(toll).isEqualByComparingTo("12.50")`), never loose checks like `isNotNull()` or `isLessThan(...)`.
- Never mock domain objects or value objects.

### 2. Application Use Case Layer (`application.usecase.*`)

- **Never mock a domain service that holds decision logic.** Mock the outbound _ports_ (`PaymentGatewayPort`, `PaymentAuditPort`) and construct the real `TollPricingService` in `@BeforeEach`.
- Mocking `TollPricingService` replaces pricing and tag-normalization decisions with a stub, allowing the use case test to pass even when the collaboration or pricing calculation is broken.

```java
// ❌ Anti-pattern: decision logic is stubbed away
@Mock private TollPricingService tollPricingService;

// ✅ Standard: real domain service over mocked outbound ports
@Mock private PaymentGatewayPort paymentGatewayPort;
@Mock private PaymentAuditPort paymentAuditPort;

@BeforeEach
void setUp() {
    useCase = new ProcessTollPaymentUseCase(
        new TollPricingService(),
        paymentGatewayPort,
        paymentAuditPort
    );
}
```

- Verify outbound port interactions with exact arguments (including conditional void calls such as `paymentAuditPort.recordHighValuePayment(...)` at and below the threshold).

## Parameterized Tests (`@ParameterizedTest`)

Whenever two or more test cases share the same arrange/act/assert shape and differ only in data (boundary hours, trip counts, vehicle classes, status values), collapse them into a single `@ParameterizedTest`:

- Use `@CsvSource` for inline input/expected pairs (e.g., boundary hours `6, 7, 8, 9, 10` or trip counts `19, 20, 21`).
- Use `@EnumSource` when asserting decisions across enum values (`AccountStatus`, `VehicleClass`).
- Always provide a descriptive `name` attribute, e.g., `@ParameterizedTest(name = "hour {0} -> peak={1}")`.

## HTTP Header & Channel Constants

Where canonical header or channel constants exist (such as `Header.X_SOURCE`), reference the constant rather than duplicating string literals in tests.
