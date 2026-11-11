package com.transurban.demo.payment.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.transurban.demo.payment.domain.model.AccountStatus;
import com.transurban.demo.payment.domain.model.TollTrip;
import com.transurban.demo.payment.domain.model.VehicleClass;
import com.transurban.demo.payment.domain.port.PaymentAuditPort;
import com.transurban.demo.payment.domain.port.PaymentGatewayPort;
import com.transurban.demo.payment.domain.service.TollPricingService;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Process Toll Payment Use Case Tests")
class ProcessTollPaymentUseCaseTest {

  @Mock private PaymentGatewayPort paymentGatewayPort;

  @Mock private PaymentAuditPort paymentAuditPort;

  private ProcessTollPaymentUseCase useCase;

  @BeforeEach
  void setUp() {
    useCase =
        new ProcessTollPaymentUseCase(
            new TollPricingService(), paymentGatewayPort, paymentAuditPort);
  }

  @Test
  @DisplayName("Should charge active account and skip high-value audit when toll is below $50.00")
  void shouldChargeBelowHighValueAuditThreshold() {
    var trip = new TollTrip(" tu-555 ", new BigDecimal("49.99"), VehicleClass.CAR, 12, 1);
    when(paymentGatewayPort.charge("ACC-1", "555", new BigDecimal("49.99"))).thenReturn("TXN-100");

    var receipt = useCase.execute("ACC-1", AccountStatus.ACTIVE, trip);

    assertThat(receipt.transactionId()).isEqualTo("TXN-100");
    assertThat(receipt.normalizedTagId()).isEqualTo("555");
    assertThat(receipt.chargedAmount()).isEqualByComparingTo("49.99");
    verify(paymentGatewayPort).charge("ACC-1", "555", new BigDecimal("49.99"));
    verify(paymentAuditPort, never()).recordHighValuePayment(any(), any(), any());
  }

  @Test
  @DisplayName("Should record high-value payment audit when toll is exactly at $50.00 threshold")
  void shouldRecordHighValueAuditAtExactFiftyDollarBoundary() {
    var trip = new TollTrip("TU-777", new BigDecimal("50.00"), VehicleClass.CAR, 12, 1);
    when(paymentGatewayPort.charge("ACC-1", "777", new BigDecimal("50.00"))).thenReturn("TXN-200");

    var receipt = useCase.execute("ACC-1", AccountStatus.ACTIVE, trip);

    assertThat(receipt.transactionId()).isEqualTo("TXN-200");
    assertThat(receipt.normalizedTagId()).isEqualTo("777");
    assertThat(receipt.chargedAmount()).isEqualByComparingTo("50.00");
    verify(paymentAuditPort).recordHighValuePayment("ACC-1", "TXN-200", new BigDecimal("50.00"));
  }

  @ParameterizedTest(name = "should reject non-active status {0}")
  @EnumSource(
      value = AccountStatus.class,
      names = {"ACTIVE"},
      mode = EnumSource.Mode.EXCLUDE)
  @DisplayName("Should reject non-active accounts without charging gateway")
  void shouldRejectNonActiveAccount(AccountStatus status) {
    var trip = new TollTrip("TU-555", new BigDecimal("10.00"), VehicleClass.CAR, 12, 1);

    assertThatThrownBy(() -> useCase.execute("ACC-2", status, trip))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("ACC-2");
    verify(paymentGatewayPort, never()).charge(any(), any(), any());
  }
}
