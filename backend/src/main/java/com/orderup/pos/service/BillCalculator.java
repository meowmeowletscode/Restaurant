package com.orderup.pos.service;

import com.orderup.pos.dto.OrderDto;
import com.orderup.pos.dto.OrderItemDto;
import com.orderup.pos.entity.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class BillCalculator {

    @Value("${app.tax-rate:0.06}")
    private BigDecimal taxRate;

    @Value("${app.service-charge-rate:0.10}")
    private BigDecimal serviceChargeRate;

    public BigDecimal subtotal(List<OrderItem> items) {
        return items.stream()
                .map(i -> i.getMenuItem().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal tax(BigDecimal subtotal) {
        return subtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal serviceCharge(BigDecimal subtotal) {
        return subtotal.multiply(serviceChargeRate).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal total(BigDecimal subtotal) {
        return subtotal.add(tax(subtotal)).add(serviceCharge(subtotal));
    }

    public BigDecimal amountPaid(Order order) {
        return order.getPayments().stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public OrderDto toDto(Order order) {
        BigDecimal subtotal = subtotal(order.getItems());
        BigDecimal tax = tax(subtotal);
        BigDecimal serviceCharge = serviceCharge(subtotal);
        BigDecimal total = subtotal.add(tax).add(serviceCharge);
        BigDecimal paid = amountPaid(order);
        BigDecimal balance = total.subtract(paid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        List<OrderItemDto> itemDtos = order.getItems().stream()
                .map(i -> new OrderItemDto(
                        i.getId(),
                        i.getMenuItem().getId(),
                        i.getMenuItem().getName(),
                        i.getMenuItem().getPrice(),
                        i.getQuantity(),
                        i.getNotes(),
                        i.getMenuItem().getPrice().multiply(BigDecimal.valueOf(i.getQuantity()))
                                .setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        return new OrderDto(
                order.getId(),
                order.getTable().getId(),
                order.getTable().getTableNumber(),
                order.getStatus(),
                itemDtos,
                subtotal,
                tax,
                serviceCharge,
                total,
                paid,
                balance,
                order.getCreatedAt()
        );
    }
}
