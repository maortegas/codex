package com.hvcargo.interfaces.web;

import com.hvcargo.application.dto.CreateOrderCommand;
import com.hvcargo.application.usecase.CreateOrderUseCase;
import com.hvcargo.domain.model.Order;
import com.hvcargo.domain.model.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@Validated
public class OrderController {

    private final CreateOrderUseCase createOrderUseCase;

    public OrderController(CreateOrderUseCase createOrderUseCase) {
        this.createOrderUseCase = createOrderUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        Order created = createOrderUseCase.handle(new CreateOrderCommand(
                request.clientId(),
                request.origin(),
                request.destination(),
                request.pickupWindowStart(),
                request.pickupWindowEnd(),
                request.cargoType(),
                request.declaredValue(),
                request.weight(),
                request.volume(),
                request.securityRequirements()
        ));
        return OrderResponse.from(created);
    }

    @GetMapping("/{orderId}/status")
    public Map<String, OrderStatus> getStatus(@PathVariable UUID orderId) {
        return Map.of("status", OrderStatus.PENDING_QUOTATION);
    }

    public record CreateOrderRequest(
            @NotNull UUID clientId,
            @NotBlank String origin,
            @NotBlank String destination,
            @NotNull OffsetDateTime pickupWindowStart,
            @NotNull OffsetDateTime pickupWindowEnd,
            @NotBlank String cargoType,
            @NotNull @DecimalMin("0.01") BigDecimal declaredValue,
            double weight,
            double volume,
            String securityRequirements
    ) {
    }

    public record OrderResponse(
            UUID id,
            OrderStatus status
    ) {
        static OrderResponse from(Order order) {
            return new OrderResponse(order.getId(), order.getStatus());
        }
    }
}
