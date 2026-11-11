package com.transurban.demo.payment.application.usecase;

import com.transurban.demo.payment.domain.model.AccountStatus;
import com.transurban.demo.payment.domain.model.TollPaymentReceipt;
import com.transurban.demo.payment.domain.model.TollTrip;
import com.transurban.demo.payment.domain.port.PaymentAuditPort;
import com.transurban.demo.payment.domain.port.PaymentGatewayPort;
import com.transurban.demo.payment.domain.service.TollPricingService;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;

@Service
public class ProcessTollPaymentUseCase {

  public static final BigDecimal HIGH_VALUE_AUDIT_THRESHOLD = new BigDecimal("50.00");

  private final TollPricingService tollPricingService;
  private final PaymentGatewayPort paymentGatewayPort;
  private final PaymentAuditPort paymentAuditPort;

  public ProcessTollPaymentUseCase(
      TollPricingService tollPricingService,
      PaymentGatewayPort paymentGatewayPort,
      PaymentAuditPort paymentAuditPort) {
    this.tollPricingService = tollPricingService;
    this.paymentGatewayPort = paymentGatewayPort;
    this.paymentAuditPort = paymentAuditPort;
  }

  public TollPaymentReceipt execute(String accountId, AccountStatus status, TollTrip trip) {
    if (status != AccountStatus.ACTIVE) {
      throw new IllegalStateException("Cannot charge non-active account: " + accountId);
    }

    String normalizedTag = tollPricingService.normalizeTagId(trip.tagId());
    BigDecimal finalAmount = tollPricingService.calculateToll(trip);

    String transactionId = paymentGatewayPort.charge(accountId, normalizedTag, finalAmount);

    if (finalAmount.compareTo(HIGH_VALUE_AUDIT_THRESHOLD) >= 0) {
      paymentAuditPort.recordHighValuePayment(accountId, transactionId, finalAmount);
    }

    return new TollPaymentReceipt(transactionId, normalizedTag, finalAmount);
  }
}
