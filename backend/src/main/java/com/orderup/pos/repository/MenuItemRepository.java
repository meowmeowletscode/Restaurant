package com.orderup.pos.repository;

import com.orderup.pos.entity.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    List<MenuItem> findByAvailableTrueOrderByNameAsc();

    List<MenuItem> findAllByOrderByNameAsc();

    @Query("SELECT COUNT(m) FROM MenuItem m WHERE m.category.id = :categoryId")
    long countByCategoryId(@Param("categoryId") Long categoryId);
}
