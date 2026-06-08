package com.orderup.pos.controller;

import com.orderup.pos.dto.*;
import com.orderup.pos.entity.OrderStatus;
import com.orderup.pos.service.*;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PosController {

    private final TableService tableService;
    private final MenuService menuService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final AiOrderParsingService aiOrderParsingService;

    public PosController(
            TableService tableService,
            MenuService menuService,
            OrderService orderService,
            PaymentService paymentService,
            AiOrderParsingService aiOrderParsingService
    ) {
        this.tableService = tableService;
        this.menuService = menuService;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.aiOrderParsingService = aiOrderParsingService;
    }

    @GetMapping("/health")
    public Map<String, Object> health(
            @Value("${app.ai.api-key:}") String aiApiKey
    ) {
        boolean aiReady = aiApiKey != null && !aiApiKey.isBlank();
        return Map.of(
                "status", "ok",
                "service", "OrderUp POS",
                "aiConfigured", aiReady
        );
    }

    @GetMapping("/tables")
    public List<TableDto> listTables() {
        return tableService.listTables();
    }

    @GetMapping("/menu")
    public List<MenuItemDto> listMenu() {
        return menuService.listAvailableItems();
    }

    @PostMapping("/tables/{tableId}/orders")
    public OrderDto openOrder(@PathVariable Long tableId) {
        return orderService.openOrder(tableId);
    }

    @GetMapping("/orders/{orderId}")
    public OrderDto getOrder(@PathVariable Long orderId) {
        return orderService.getOrder(orderId);
    }

    @PostMapping("/orders/{orderId}/items")
    public OrderDto addItems(@PathVariable Long orderId, @Valid @RequestBody List<AddOrderItemRequest> items) {
        return orderService.addItems(orderId, items);
    }

    @PostMapping("/orders/{orderId}/items/{itemId}/quantity")
    public ResponseEntity<OrderDto> updateItemQuantity(
            @PathVariable Long orderId,
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateOrderItemRequest request
    ) {
        OrderDto result = orderService.updateItemQuantity(orderId, itemId, request.quantity());
        return result == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(result);
    }

    @DeleteMapping("/orders/{orderId}/items/{itemId}")
    public ResponseEntity<OrderDto> removeItem(@PathVariable Long orderId, @PathVariable Long itemId) {
        OrderDto result = orderService.removeItem(orderId, itemId);
        return result == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(result);
    }

    @DeleteMapping("/orders/{orderId}")
    public ResponseEntity<Void> cancelOrder(@PathVariable Long orderId) {
        orderService.cancelIfEmpty(orderId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/orders/{orderId}/status")
    public OrderDto updateStatus(@PathVariable Long orderId, @RequestBody Map<String, String> body) {
        OrderStatus status = OrderStatus.valueOf(body.get("status"));
        return orderService.updateStatus(orderId, status);
    }

    @PostMapping("/orders/{orderId}/payments")
    public OrderDto pay(@PathVariable Long orderId, @Valid @RequestBody PaymentRequest request) {
        return paymentService.recordPayment(orderId, request);
    }

    @PostMapping("/ai/parse-order")
    public ParseOrderResponse parseOrder(@Valid @RequestBody ParseOrderRequest request) {
        return aiOrderParsingService.parseOrder(request.freeText());
    }
}
