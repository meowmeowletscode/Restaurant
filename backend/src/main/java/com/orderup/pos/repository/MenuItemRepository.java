package com.orderup.pos.repository;

import com.orderup.pos.entity.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    List<MenuItem> findByAvailableTrueOrderByNameAsc();

    List<MenuItem> findAllByOrderByNameAsc();
}
