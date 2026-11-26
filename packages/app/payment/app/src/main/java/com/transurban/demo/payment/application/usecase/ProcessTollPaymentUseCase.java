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

  // Payments of $50.00 or more must be logged to the compliance audit port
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
    // 1. Reject suspended or closed accounts before attempting to charge
    if (status != AccountStatus.ACTIVE) {
      throw new IllegalStateException("Cannot charge non-active account: " + accountId);
    }

    // 2. Normalize the tag ID and calculate the final toll price
    String normalizedTag = tollPricingService.normalizeTagId(trip.tagId());
    BigDecimal finalAmount = tollPricingService.calculateToll(trip);

    // 3. Charge the customer's account through the payment gateway port
    String transactionId = paymentGatewayPort.charge(accountId, normalizedTag, finalAmount);

    // 4. Record a compliance audit entry whenever the payment is $50.00 or higher
    if (finalAmount.compareTo(HIGH_VALUE_AUDIT_THRESHOLD) >= 0) {
      paymentAuditPort.recordHighValuePayment(accountId, transactionId, finalAmount);
    }

    // 5. Return the payment receipt
    return new TollPaymentReceipt(transactionId, normalizedTag, finalAmount);
  }
}
