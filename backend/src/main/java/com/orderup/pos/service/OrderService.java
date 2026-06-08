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

            OrderItem item = OrderItem.builder()
                    .order(order)
                    .menuItem(menuItem)
                    .quantity(req.quantity())
                    .notes(req.notes())
                    .build();
            order.getItems().add(item);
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
}
