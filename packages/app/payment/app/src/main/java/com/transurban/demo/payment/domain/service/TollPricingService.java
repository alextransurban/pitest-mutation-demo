package com.transurban.demo.payment.domain.service;

import com.transurban.demo.payment.domain.model.TollTrip;
import com.transurban.demo.payment.domain.model.VehicleClass;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class TollPricingService {

  public static final int PEAK_SURCHARGE_CENTS = 250;
  public static final int LOYALTY_DISCOUNT_PERCENT = 15;
  public static final int MAX_LOYALTY_DISCOUNT_CENTS = 1000;
  public static final int LOYALTY_TRIP_THRESHOLD = 20;
  public static final int PEAK_START_HOUR = 7;
  public static final int PEAK_END_HOUR = 9;

  public BigDecimal calculateToll(TollTrip trip) {
    int baseCents = trip.baseToll().movePointRight(2).intValueExact();
    int subtotalCents = (baseCents * multiplierPercentFor(trip.vehicleClass())) / 100;

    if (isPeakHour(trip.hourOfDay())) {
      subtotalCents = subtotalCents + PEAK_SURCHARGE_CENTS;
    }

    if (trip.monthlyTripCount() >= LOYALTY_TRIP_THRESHOLD) {
      int rawDiscountCents = (subtotalCents * LOYALTY_DISCOUNT_PERCENT) / 100;
      int cappedDiscountCents = Math.min(rawDiscountCents, MAX_LOYALTY_DISCOUNT_CENTS);
      subtotalCents = subtotalCents - cappedDiscountCents;
    }

    return BigDecimal.valueOf(subtotalCents, 2).setScale(2, RoundingMode.HALF_UP);
  }

  public boolean isPeakHour(int hourOfDay) {
    return hourOfDay >= PEAK_START_HOUR && hourOfDay <= PEAK_END_HOUR;
  }

  public String normalizeTagId(String rawTag) {
    String trimmed = rawTag.trim().toUpperCase();
    if (trimmed.startsWith("TU-")) {
      int dashIndex = trimmed.indexOf('-');
      if (dashIndex > 0) {
        return trimmed.substring(dashIndex + 1);
      }
    }
    return trimmed;
  }

  private int multiplierPercentFor(VehicleClass vehicleClass) {
    return switch (vehicleClass) {
      case CAR -> 100;
      case LIGHT_COMMERCIAL -> 150;
      case HEAVY_VEHICLE -> 300;
    };
  }
}
