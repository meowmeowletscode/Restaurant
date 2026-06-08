package com.orderup.pos.service;

import com.orderup.pos.dto.OrderDto;
import com.orderup.pos.dto.PaymentRequest;
import com.orderup.pos.entity.*;
import com.orderup.pos.exception.BadRequestException;
import com.orderup.pos.exception.ResourceNotFoundException;
import com.orderup.pos.repository.OrderRepository;
import com.orderup.pos.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Service
@Transactional
public class PaymentService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final BillCalculator billCalculator;

    public PaymentService(
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            BillCalculator billCalculator
    ) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.billCalculator = billCalculator;
    }

    public OrderDto recordPayment(Long orderId, PaymentRequest request) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if (order.getStatus() == OrderStatus.PAID) {
            throw new BadRequestException("Order is already fully paid");
        }

        BigDecimal amount = request.amount();
        if (request.splitCount() != null && request.splitCount() > 1) {
            BigDecimal total = billCalculator.total(billCalculator.subtotal(order.getItems()));
            amount = total.divide(BigDecimal.valueOf(request.splitCount()), 2, RoundingMode.HALF_UP);
        }

        Payment payment = Payment.builder()
                .order(order)
                .amount(amount)
                .method(request.method())
                .createdAt(Instant.now())
                .build();
        order.getPayments().add(payment);
        paymentRepository.save(payment);

        order.getTable().setStatus(TableStatus.PAYING);
        OrderDto updated = billCalculator.toDto(order);
        if (updated.balanceDue().compareTo(BigDecimal.ZERO) <= 0) {
            order.setStatus(OrderStatus.PAID);
            order.getTable().setStatus(TableStatus.FREE);
        }
        order.setUpdatedAt(Instant.now());

        return billCalculator.toDto(orderRepository.findByIdWithDetails(orderId).orElseThrow());
    }
}
