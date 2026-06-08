package com.orderup.pos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ParseOrderRequest(
        @NotNull Long tableId,
        @NotBlank String freeText
) {}
