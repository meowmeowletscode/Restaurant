package com.orderup.pos.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddOrderItemRequest(
        @NotNull Long menuItemId,
        @NotNull @Min(1) Integer quantity,
        String notes
) {}
