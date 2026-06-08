package com.orderup.pos.repository;

import com.orderup.pos.entity.MenuCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MenuCategoryRepository extends JpaRepository<MenuCategory, Long> {

    List<MenuCategory> findAllByOrderByNameAsc();

    Optional<MenuCategory> findByNameIgnoreCase(String name);
}
