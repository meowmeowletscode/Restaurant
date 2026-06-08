package com.orderup.pos.dto;

import java.math.BigDecimal;

public record OrderItemDto(
        Long id,
        Long menuItemId,
        String menuItemName,
        BigDecimal unitPrice,
        Integer quantity,
        String notes,
        BigDecimal lineTotal
) {}
