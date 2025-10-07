package com.hvcargo.infrastructure.persistence;

import com.hvcargo.domain.model.Order;
import com.hvcargo.domain.repository.OrderRepository;
import com.hvcargo.infrastructure.persistence.entity.OrderEntity;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class OrderRepositoryAdapter implements OrderRepository {

    private final OrderJpaRepository jpaRepository;

    public OrderRepositoryAdapter(OrderJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Order save(Order order) {
        OrderEntity saved = jpaRepository.save(OrderEntity.fromDomain(order));
        return saved.toDomain();
    }

    @Override
    public Optional<Order> findById(UUID id) {
        return jpaRepository.findById(id).map(OrderEntity::toDomain);
    }
}
