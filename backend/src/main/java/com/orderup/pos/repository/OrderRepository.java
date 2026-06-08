package com.orderup.pos.repository;

import com.orderup.pos.entity.Order;
import com.orderup.pos.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT o FROM Order o JOIN FETCH o.table LEFT JOIN FETCH o.items i LEFT JOIN FETCH i.menuItem WHERE o.id = :id")
    Optional<Order> findByIdWithDetails(Long id);

    Optional<Order> findFirstByTableIdAndStatusNotOrderByCreatedAtDesc(Long tableId, OrderStatus status);

    @Query("""
            SELECT DISTINCT o FROM Order o
            JOIN FETCH o.table
            LEFT JOIN FETCH o.items
            WHERE o.table.id = :tableId AND o.status <> :status
            ORDER BY o.createdAt DESC
            """)
    List<Order> findActiveOrdersForTable(@Param("tableId") Long tableId, @Param("status") OrderStatus status);

    List<Order> findByStatusNot(OrderStatus status);
}
