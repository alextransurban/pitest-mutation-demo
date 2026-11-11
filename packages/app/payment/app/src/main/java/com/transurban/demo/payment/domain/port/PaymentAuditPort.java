package com.transurban.demo.payment.domain.port;

import java.math.BigDecimal;

public interface PaymentAuditPort {

  void recordHighValuePayment(String accountId, String transactionId, BigDecimal amount);
}
