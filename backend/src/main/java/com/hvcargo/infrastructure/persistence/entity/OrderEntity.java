package com.hvcargo.infrastructure.persistence.entity;

import com.hvcargo.domain.model.Order;
import com.hvcargo.domain.model.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class OrderEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID clientId;

    @Column(nullable = false)
    private String origin;

    @Column(nullable = false)
    private String destination;

    private OffsetDateTime pickupWindowStart;

    private OffsetDateTime pickupWindowEnd;

    private String cargoType;

    private BigDecimal declaredValue;

    private double weight;

    private double volume;

    private String securityRequirements;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    public static OrderEntity fromDomain(Order order) {
        OrderEntity entity = new OrderEntity();
        entity.id = order.getId();
        entity.clientId = order.getClientId();
        entity.origin = order.getOrigin();
        entity.destination = order.getDestination();
        entity.pickupWindowStart = order.getPickupWindowStart();
        entity.pickupWindowEnd = order.getPickupWindowEnd();
        entity.cargoType = order.getCargoType();
        entity.declaredValue = order.getDeclaredValue();
        entity.weight = order.getWeight();
        entity.volume = order.getVolume();
        entity.securityRequirements = order.getSecurityRequirements();
        entity.status = order.getStatus();
        return entity;
    }

    public Order toDomain() {
        return new Order(id, clientId, origin, destination, pickupWindowStart, pickupWindowEnd,
                cargoType, declaredValue, weight, volume, securityRequirements, status);
    }
}
