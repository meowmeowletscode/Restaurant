package com.orderup.pos.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderItemRequest(
        @NotNull @Min(1) Integer quantity
) {}
