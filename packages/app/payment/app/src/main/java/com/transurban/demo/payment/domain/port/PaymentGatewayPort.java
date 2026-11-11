package com.transurban.demo.payment.domain.port;

import java.math.BigDecimal;

public interface PaymentGatewayPort {

  String charge(String accountId, String normalizedTagId, BigDecimal amount);
}
