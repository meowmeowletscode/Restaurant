package com.orderup.pos.dto;

import java.util.List;

public record ParseOrderResponse(
        List<ParsedOrderItemDto> items,
        String rawAiResponse
) {}
