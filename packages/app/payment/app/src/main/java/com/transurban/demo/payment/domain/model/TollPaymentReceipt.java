package com.transurban.demo.payment.domain.model;

import java.math.BigDecimal;

public record TollPaymentReceipt(
    String transactionId, String normalizedTagId, BigDecimal chargedAmount) {}
