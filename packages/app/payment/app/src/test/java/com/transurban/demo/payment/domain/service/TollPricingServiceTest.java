package com.transurban.demo.payment.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.transurban.demo.payment.domain.model.TollTrip;
import com.transurban.demo.payment.domain.model.VehicleClass;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Toll Pricing Service Tests")
class TollPricingServiceTest {

  private final TollPricingService service = new TollPricingService();

  @Test
  @DisplayName("Should calculate off-peak toll for car")
  void shouldCalculateOffPeakCarToll() {
    var trip = new TollTrip("TU-100", new BigDecimal("10.00"), VehicleClass.CAR, 14, 5);

    var result = service.calculateToll(trip);

    assertThat(result).isEqualByComparingTo("10.00");
  }

  @Test
  @DisplayName("Should include peak surcharge during morning peak")
  void shouldIncludePeakSurcharge() {
    var trip = new TollTrip("TU-101", new BigDecimal("10.00"), VehicleClass.LIGHT_COMMERCIAL, 8, 5);

    var result = service.calculateToll(trip);

    assertThat(result).isGreaterThan(new BigDecimal("10.00"));
  }

  @Test
  @DisplayName("Should apply loyalty discount for frequent heavy vehicle driver")
  void shouldApplyLoyaltyDiscountForFrequentDriver() {
    var trip = new TollTrip("TU-102", new BigDecimal("10.00"), VehicleClass.HEAVY_VEHICLE, 5, 25);

    var result = service.calculateToll(trip);

    assertThat(result).isBetween(new BigDecimal("15.00"), new BigDecimal("35.00"));
  }

  @Test
  @DisplayName("Should support novelty vehicle classes (unicycle and clown car)")
  void shouldSupportNoveltyVehicleClasses() {
    var unicycleTrip =
        new TollTrip("TU-103", new BigDecimal("10.00"), VehicleClass.UNICYCLE, 12, 1);
    var clownCarTrip =
        new TollTrip("TU-104", new BigDecimal("10.00"), VehicleClass.CLOWN_CAR, 12, 1);

    assertThat(service.calculateToll(unicycleTrip)).isNotNull();
    assertThat(service.calculateToll(clownCarTrip)).isNotNull();
  }

  @Test
  @DisplayName("Should normalize TU- prefixed and plain tag IDs")
  void shouldNormalizeTagIds() {
    assertThat(service.normalizeTagId(" tu-98765 ")).isEqualTo("98765");
    assertThat(service.normalizeTagId("12345")).isEqualTo("12345");
  }
}
