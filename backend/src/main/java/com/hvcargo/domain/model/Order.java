package com.hvcargo.domain.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public class Order {

    private final UUID id;
    private final UUID clientId;
    private final String origin;
    private final String destination;
    private final OffsetDateTime pickupWindowStart;
    private final OffsetDateTime pickupWindowEnd;
    private final String cargoType;
    private final BigDecimal declaredValue;
    private final double weight;
    private final double volume;
    private final String securityRequirements;
    private final OrderStatus status;

    public Order(UUID id, UUID clientId, String origin, String destination,
                 OffsetDateTime pickupWindowStart, OffsetDateTime pickupWindowEnd,
                 String cargoType, BigDecimal declaredValue, double weight, double volume,
                 String securityRequirements, OrderStatus status) {
        this.id = id;
        this.clientId = clientId;
        this.origin = origin;
        this.destination = destination;
        this.pickupWindowStart = pickupWindowStart;
        this.pickupWindowEnd = pickupWindowEnd;
        this.cargoType = cargoType;
        this.declaredValue = declaredValue;
        this.weight = weight;
        this.volume = volume;
        this.securityRequirements = securityRequirements;
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public UUID getClientId() {
        return clientId;
    }

    public String getOrigin() {
        return origin;
    }

    public String getDestination() {
        return destination;
    }

    public OffsetDateTime getPickupWindowStart() {
        return pickupWindowStart;
    }

    public OffsetDateTime getPickupWindowEnd() {
        return pickupWindowEnd;
    }

    public String getCargoType() {
        return cargoType;
    }

    public BigDecimal getDeclaredValue() {
        return declaredValue;
    }

    public double getWeight() {
        return weight;
    }

    public double getVolume() {
        return volume;
    }

    public String getSecurityRequirements() {
        return securityRequirements;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Order withStatus(OrderStatus nextStatus) {
        return new Order(id, clientId, origin, destination, pickupWindowStart, pickupWindowEnd,
                cargoType, declaredValue, weight, volume, securityRequirements, nextStatus);
    }
}
