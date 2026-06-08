package com.orderup.pos.service;

import com.orderup.pos.dto.TableDto;
import com.orderup.pos.entity.DiningTable;
import com.orderup.pos.entity.Order;
import com.orderup.pos.entity.OrderStatus;
import com.orderup.pos.entity.TableStatus;
import com.orderup.pos.repository.DiningTableRepository;
import com.orderup.pos.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TableService {

    private final DiningTableRepository tableRepository;
    private final OrderRepository orderRepository;

    public TableService(DiningTableRepository tableRepository, OrderRepository orderRepository) {
        this.tableRepository = tableRepository;
        this.orderRepository = orderRepository;
    }

    public List<TableDto> listTables() {
        return tableRepository.findAllByOrderByTableNumberAsc().stream()
                .map(this::toDto)
                .toList();
    }

    private TableDto toDto(DiningTable table) {
        Order activeOrder = orderRepository
                .findActiveOrdersForTable(table.getId(), OrderStatus.PAID)
                .stream()
                .findFirst()
                .orElse(null);

        boolean hasItems = activeOrder != null && !activeOrder.getItems().isEmpty();
        Long activeOrderId = hasItems ? activeOrder.getId() : null;
        TableStatus status = resolveStatus(table, activeOrder);

        return new TableDto(table.getId(), table.getTableNumber(), status, activeOrderId);
    }

    private TableStatus resolveStatus(DiningTable table, Order activeOrder) {
        if (activeOrder == null) {
            return TableStatus.FREE;
        }
        if (activeOrder.getStatus() == OrderStatus.PAID) {
            return TableStatus.FREE;
        }
        if (activeOrder.getItems().isEmpty()) {
            return TableStatus.FREE;
        }
        if (table.getStatus() == TableStatus.PAYING) {
            return TableStatus.PAYING;
        }
        return TableStatus.OCCUPIED;
    }
}
