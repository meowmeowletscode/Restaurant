package com.orderup.pos.dto;

import com.orderup.pos.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDto(
        Long id,
        Long tableId,
        Integer tableNumber,
        OrderStatus status,
        List<OrderItemDto> items,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal serviceCharge,
        BigDecimal total,
        BigDecimal amountPaid,
        BigDecimal balanceDue,
        Instant createdAt
) {}
