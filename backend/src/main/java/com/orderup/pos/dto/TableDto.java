package com.orderup.pos.dto;

import com.orderup.pos.entity.TableStatus;

public record TableDto(
        Long id,
        Integer tableNumber,
        TableStatus status,
        Long activeOrderId
) {}
