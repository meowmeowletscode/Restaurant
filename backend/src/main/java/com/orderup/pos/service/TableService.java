package com.orderup.pos.service;

import com.orderup.pos.dto.TableDto;
import com.orderup.pos.entity.DiningTable;
import com.orderup.pos.entity.OrderStatus;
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
        Long activeOrderId = orderRepository
                .findFirstByTableIdAndStatusNotOrderByCreatedAtDesc(table.getId(), OrderStatus.PAID)
                .map(o -> o.getId())
                .orElse(null);
        return new TableDto(table.getId(), table.getTableNumber(), table.getStatus(), activeOrderId);
    }
}
