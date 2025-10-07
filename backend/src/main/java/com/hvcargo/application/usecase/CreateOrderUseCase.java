package com.hvcargo.application.usecase;

import com.hvcargo.application.dto.CreateOrderCommand;
import com.hvcargo.domain.model.Order;
import com.hvcargo.domain.model.OrderStatus;
import com.hvcargo.domain.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class CreateOrderUseCase {

    private final OrderRepository orderRepository;
    private final Clock clock;

    public CreateOrderUseCase(OrderRepository orderRepository, Clock clock) {
        this.orderRepository = orderRepository;
        this.clock = clock;
    }

    public Order handle(CreateOrderCommand command) {
        validate(command);
        Order order = new Order(
                UUID.randomUUID(),
                command.clientId(),
                command.origin(),
                command.destination(),
                command.pickupWindowStart(),
                command.pickupWindowEnd(),
                command.cargoType(),
                command.declaredValue(),
                command.weight(),
                command.volume(),
                command.securityRequirements(),
                determineInitialStatus(command)
        );
        return orderRepository.save(order);
    }

    private void validate(CreateOrderCommand command) {
        if (command.declaredValue() == null || command.declaredValue().signum() <= 0) {
            throw new IllegalArgumentException("Declared value must be positive");
        }
        if (command.origin() == null || command.origin().isBlank()) {
            throw new IllegalArgumentException("Origin is required");
        }
        if (command.destination() == null || command.destination().isBlank()) {
            throw new IllegalArgumentException("Destination is required");
        }
        if (command.pickupWindowStart() == null || command.pickupWindowEnd() == null) {
            throw new IllegalArgumentException("Pickup window is required");
        }
        if (command.pickupWindowEnd().isBefore(command.pickupWindowStart())) {
            throw new IllegalArgumentException("Pickup window end must be after start");
        }
    }

    private OrderStatus determineInitialStatus(CreateOrderCommand command) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        boolean isHighValue = command.declaredValue().compareTo(new java.math.BigDecimal("100000")) > 0;
        if (isHighValue) {
            return OrderStatus.SECURITY_REVIEW;
        }
        if (command.pickupWindowStart().isBefore(now)) {
            return OrderStatus.PENDING_QUOTATION;
        }
        return OrderStatus.PENDING_QUOTATION;
    }
}
