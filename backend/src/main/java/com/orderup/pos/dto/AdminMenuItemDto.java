package com.orderup.pos.dto;

import java.math.BigDecimal;

public record AdminMenuItemDto(
        Long id,
        String name,
        BigDecimal price,
        Long categoryId,
        String categoryName,
        Boolean available
) {}
