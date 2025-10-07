package com.hvcargo.application.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateOrderCommand(
        UUID clientId,
        String origin,
        String destination,
        OffsetDateTime pickupWindowStart,
        OffsetDateTime pickupWindowEnd,
        String cargoType,
        BigDecimal declaredValue,
        double weight,
        double volume,
        String securityRequirements
) {
}
