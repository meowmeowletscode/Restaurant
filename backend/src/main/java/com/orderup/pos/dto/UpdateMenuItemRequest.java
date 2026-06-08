package com.orderup.pos.dto;

import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record UpdateMenuItemRequest(
        String name,
        @DecimalMin("0.01") BigDecimal price,
        Long categoryId,
        Boolean available
) {}
