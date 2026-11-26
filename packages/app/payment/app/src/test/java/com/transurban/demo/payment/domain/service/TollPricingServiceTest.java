package com.transurban.demo.payment.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.transurban.demo.payment.domain.model.TollTrip;
import com.transurban.demo.payment.domain.model.VehicleClass;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Toll Pricing Service Tests")
class TollPricingServiceTest {

  private final TollPricingService service = new TollPricingService();

  @ParameterizedTest(name = "hour {0} -> peak={1}")
  @CsvSource({"6, false", "7, true", "8, true", "9, true", "10, false"})
  @DisplayName("Should classify peak hours accurately at 7am and 9am boundaries")
  void shouldClassifyPeakHoursAtBoundaries(int hourOfDay, boolean expectedPeak) {
    assertThat(service.isPeakHour(hourOfDay)).isEqualTo(expectedPeak);
  }

  @ParameterizedTest(name = "base={0}, class={1}, hour={2}, trips={3} -> expected toll={4}")
  @CsvSource({
    "10.00, UNICYCLE,         14,  1,  5.00",
    "10.00, CAR,              6,  5, 10.00",
    "10.00, CAR,              7,  5, 12.50",
    "10.00, CAR,              9,  5, 12.50",
    "10.00, CAR,             10,  5, 10.00",
    "10.00, LIGHT_COMMERCIAL, 8, 19, 17.50",
    "10.00, LIGHT_COMMERCIAL, 8, 20, 14.88",
    "10.00, HEAVY_VEHICLE,    5, 20, 25.50",
    "10.00, CLOWN_CAR,       14,  1, 50.00",
    "25.00, HEAVY_VEHICLE,    8, 25, 67.50"
  })
  @DisplayName(
      "Should calculate exact toll across vehicle classes, peak boundaries, loyalty threshold, and $10 cap")
  void shouldCalculateExactToll(
      BigDecimal baseToll,
      VehicleClass vehicleClass,
      int hourOfDay,
      int monthlyTripCount,
      BigDecimal expectedToll) {
    var trip = new TollTrip("TU-100", baseToll, vehicleClass, hourOfDay, monthlyTripCount);

    var result = service.calculateToll(trip);

    assertThat(result).isEqualByComparingTo(expectedToll);
  }

  @ParameterizedTest(name = "raw tag ''{0}'' -> normalized ''{1}''")
  @CsvSource({
    "' tu-98765 ', 98765",
    "'TU-0001',    0001",
    "'12345',      12345",
    "'-12345',     -12345"
  })
  @DisplayName("Should normalize TU- prefixed and plain tag IDs")
  void shouldNormalizeTagIds(String rawTag, String expectedNormalized) {
    assertThat(service.normalizeTagId(rawTag)).isEqualTo(expectedNormalized);
  }
}
