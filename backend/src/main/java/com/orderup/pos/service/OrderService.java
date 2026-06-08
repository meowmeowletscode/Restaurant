package com.orderup.pos.service;

import com.orderup.pos.dto.AddOrderItemRequest;
import com.orderup.pos.dto.OrderDto;
import com.orderup.pos.entity.*;
import com.orderup.pos.exception.BadRequestException;
import com.orderup.pos.exception.ResourceNotFoundException;
import com.orderup.pos.repository.DiningTableRepository;
import com.orderup.pos.repository.MenuItemRepository;
import com.orderup.pos.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final DiningTableRepository tableRepository;
    private final MenuItemRepository menuItemRepository;
    private final BillCalculator billCalculator;

    public OrderService(
            OrderRepository orderRepository,
            DiningTableRepository tableRepository,
            MenuItemRepository menuItemRepository,
            BillCalculator billCalculator
    ) {
        this.orderRepository = orderRepository;
        this.tableRepository = tableRepository;
        this.menuItemRepository = menuItemRepository;
        this.billCalculator = billCalculator;
    }

    public OrderDto getOrder(Long orderId) {
        return billCalculator.toDto(findOrderWithDetails(orderId));
    }

    public OrderDto openOrder(Long tableId) {
        DiningTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found: " + tableId));

        var existing = orderRepository.findFirstByTableIdAndStatusNotOrderByCreatedAtDesc(tableId, OrderStatus.PAID);
        if (existing.isPresent()) {
            Order existingOrder = orderRepository.findByIdWithDetails(existing.get().getId()).orElseThrow();
            if (!existingOrder.getItems().isEmpty()) {
                throw new BadRequestException("Table already has an active order");
            }
            return billCalculator.toDto(existingOrder);
        }

        Order order = Order.builder()
                .table(table)
                .status(OrderStatus.OPEN)
                .build();
        table.setStatus(TableStatus.FREE);
        orderRepository.save(order);
        return billCalculator.toDto(orderRepository.findByIdWithDetails(order.getId()).orElseThrow());
    }

    public OrderDto addItems(Long orderId, List<AddOrderItemRequest> requests) {
        Order order = findOrderWithDetails(orderId);
        ensureModifiable(order);

        for (AddOrderItemRequest req : requests) {
            MenuItem menuItem = menuItemRepository.findById(req.menuItemId())
                    .orElseThrow(() -> new ResourceNotFoundException("Menu item not found: " + req.menuItemId()));
            if (!Boolean.TRUE.equals(menuItem.getAvailable())) {
                throw new BadRequestException("Menu item unavailable: " + menuItem.getName());
            }

            OrderItem existing = findMatchingLine(order, menuItem.getId(), req.notes());
            if (existing != null) {
                existing.setQuantity(existing.getQuantity() + req.quantity());
            } else {
                order.getItems().add(OrderItem.builder()
                        .order(order)
                        .menuItem(menuItem)
                        .quantity(req.quantity())
                        .notes(req.notes())
                        .build());
            }
        }

        order.setUpdatedAt(Instant.now());
        syncTableStatus(order);
        return billCalculator.toDto(orderRepository.findByIdWithDetails(orderId).orElseThrow());
    }

    public OrderDto updateStatus(Long orderId, OrderStatus status) {
        Order order = findOrderWithDetails(orderId);
        order.setStatus(status);
        order.setUpdatedAt(Instant.now());

        syncTableStatus(order);
        return billCalculator.toDto(order);
    }

    public OrderDto updateItemQuantity(Long orderId, Long itemId, int quantity) {
        if (quantity < 1) {
            return removeItem(orderId, itemId);
        }
        Order order = findOrderWithDetails(orderId);
        ensureModifiable(order);

        OrderItem item = order.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Order item not found: " + itemId));

        item.setQuantity(quantity);
        order.setUpdatedAt(Instant.now());
        syncTableStatus(order);
        return billCalculator.toDto(order);
    }

    public OrderDto removeItem(Long orderId, Long itemId) {
        Order order = findOrderWithDetails(orderId);
        ensureModifiable(order);

        boolean removed = order.getItems().removeIf(i -> i.getId().equals(itemId));
        if (!removed) {
            throw new ResourceNotFoundException("Order item not found: " + itemId);
        }
        order.setUpdatedAt(Instant.now());
        if (order.getItems().isEmpty()) {
            cancelEmptyOrder(order);
            return null;
        }
        syncTableStatus(order);
        return billCalculator.toDto(order);
    }

    public void cancelIfEmpty(Long orderId) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        if (!order.getItems().isEmpty()) {
            throw new BadRequestException("Cannot cancel an order that has items");
        }
        cancelEmptyOrder(order);
    }

    private void cancelEmptyOrder(Order order) {
        order.getTable().setStatus(TableStatus.FREE);
        orderRepository.delete(order);
    }

    private void syncTableStatus(Order order) {
        DiningTable table = order.getTable();
        if (order.getStatus() == OrderStatus.PAID) {
            table.setStatus(TableStatus.FREE);
        } else if (order.getItems().isEmpty()) {
            table.setStatus(TableStatus.FREE);
        } else if (table.getStatus() != TableStatus.PAYING) {
            table.setStatus(TableStatus.OCCUPIED);
        }
    }

    private Order findOrderWithDetails(Long orderId) {
        return orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
    }

    private void ensureModifiable(Order order) {
        if (order.getStatus() == OrderStatus.PAID) {
            throw new BadRequestException("Cannot modify a paid order");
        }
    }

    private OrderItem findMatchingLine(Order order, Long menuItemId, String notes) {
        return order.getItems().stream()
                .filter(i -> i.getMenuItem().getId().equals(menuItemId) && notesEqual(i.getNotes(), notes))
                .findFirst()
                .orElse(null);
    }

    private boolean notesEqual(String a, String b) {
        String left = a == null || a.isBlank() ? "" : a.trim();
        String right = b == null || b.isBlank() ? "" : b.trim();
        return left.equalsIgnoreCase(right);
    }
}
