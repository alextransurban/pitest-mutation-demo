package com.transurban.demo.payment.domain.model;

import java.math.BigDecimal;

public record TollTrip(
    String tagId,
    BigDecimal baseToll,
    VehicleClass vehicleClass,
    int hourOfDay,
    int monthlyTripCount) {}
