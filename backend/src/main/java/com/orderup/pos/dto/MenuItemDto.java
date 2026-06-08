package com.orderup.pos.dto;

import java.math.BigDecimal;

public record MenuItemDto(
        Long id,
        String name,
        BigDecimal price,
        String categoryName
) {}
