package com.orderup.pos.dto;

public record ParsedOrderItemDto(
        Long menuItemId,
        String menuItemName,
        Integer quantity,
        String notes
) {}
