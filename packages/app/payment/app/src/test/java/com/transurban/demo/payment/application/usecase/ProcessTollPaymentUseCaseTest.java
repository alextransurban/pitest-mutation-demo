package com.transurban.demo.payment.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Process Toll Payment Use Case Tests")
class ProcessTollPaymentUseCaseTest {

  @Mock private TollPricingService tollPricingService;

  @Mock private PaymentGatewayPort paymentGatewayPort;

  @Mock private PaymentAuditPort paymentAuditPort;

  private ProcessTollPaymentUseCase useCase;

  @BeforeEach
  void setUp() {
    useCase =
        new ProcessTollPaymentUseCase(tollPricingService, paymentGatewayPort, paymentAuditPort);
  }

  @Test
  @DisplayName("Should charge active account for toll trip")
  void shouldChargeActiveAccount() {
    var trip = new TollTrip("TU-555", new BigDecimal("20.00"), VehicleClass.HEAVY_VEHICLE, 8, 2);
    when(tollPricingService.normalizeTagId(any())).thenReturn("555");
    when(tollPricingService.calculateToll(any())).thenReturn(new BigDecimal("60.00"));
    when(paymentGatewayPort.charge(eq("ACC-1"), any(), any())).thenReturn("TXN-999");

    var receipt = useCase.execute("ACC-1", AccountStatus.ACTIVE, trip);

    assertThat(receipt).isNotNull();
    verify(paymentGatewayPort).charge(eq("ACC-1"), any(), any());
  }

  @Test
  @DisplayName("Should reject suspended account")
  void shouldRejectSuspendedAccount() {
    var trip = new TollTrip("TU-555", new BigDecimal("10.00"), VehicleClass.CAR, 12, 1);

    assertThatThrownBy(() -> useCase.execute("ACC-2", AccountStatus.SUSPENDED, trip))
        .isInstanceOf(IllegalStateException.class);
  }
}
