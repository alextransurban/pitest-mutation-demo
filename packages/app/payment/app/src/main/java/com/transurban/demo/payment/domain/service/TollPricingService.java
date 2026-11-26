package com.transurban.demo.payment.domain.service;

import com.transurban.demo.payment.domain.model.TollTrip;
import com.transurban.demo.payment.domain.model.VehicleClass;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class TollPricingService {

  // $2.50 surcharge added during morning peak hours (7am - 9am inclusive)
  public static final int PEAK_SURCHARGE_CENTS = 250;
  public static final int PEAK_START_HOUR = 7;
  public static final int PEAK_END_HOUR = 9;

  // 15% loyalty discount once a driver reaches 20+ trips in a month (capped at $10.00)
  public static final int LOYALTY_TRIP_THRESHOLD = 20;
  public static final int LOYALTY_DISCOUNT_PERCENT = 15;
  public static final int MAX_LOYALTY_DISCOUNT_CENTS = 1000;

  public BigDecimal calculateToll(TollTrip trip) {
    // 1. Convert base toll dollars to cents and apply the vehicle class multiplier
    int baseCents = trip.baseToll().movePointRight(2).intValueExact();
    int subtotalCents = (baseCents * multiplierPercentFor(trip.vehicleClass())) / 100;

    // 2. Add $2.50 peak surcharge if the trip occurred between 7am and 9am
    if (isPeakHour(trip.hourOfDay())) {
      subtotalCents = subtotalCents + PEAK_SURCHARGE_CENTS;
    }

    // 3. Subtract 15% frequent-driver discount (for 20+ monthly trips), capped at $10.00
    if (trip.monthlyTripCount() >= LOYALTY_TRIP_THRESHOLD) {
      int rawDiscountCents = (subtotalCents * LOYALTY_DISCOUNT_PERCENT) / 100;
      int cappedDiscountCents = Math.min(rawDiscountCents, MAX_LOYALTY_DISCOUNT_CENTS);
      subtotalCents = subtotalCents - cappedDiscountCents;
    }

    // 4. Convert total cents back to a 2-decimal dollar amount
    return BigDecimal.valueOf(subtotalCents, 2).setScale(2, RoundingMode.HALF_UP);
  }

  public boolean isPeakHour(int hourOfDay) {
    // Morning peak window is 7:00am through 9:00am (inclusive)
    return hourOfDay >= PEAK_START_HOUR && hourOfDay <= PEAK_END_HOUR;
  }

  public String normalizeTagId(String rawTag) {
    // Strip whitespace, uppercase, and remove the optional "TU-" prefix (e.g. "tu-98765" ->
    // "98765")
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
    // Unicycle = 0.5x (50%), Car = 1.0x (100%), Light Commercial = 1.5x (150%),
    // Heavy Vehicle = 3.0x (300%), Clown Car = 5.0x (500%)
    return switch (vehicleClass) {
      case UNICYCLE -> 50;
      case CAR -> 100;
      case LIGHT_COMMERCIAL -> 150;
      case HEAVY_VEHICLE -> 300;
      case CLOWN_CAR -> 500;
    };
  }
}
