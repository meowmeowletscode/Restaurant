package com.orderup.pos.repository;

import com.orderup.pos.entity.DiningTable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DiningTableRepository extends JpaRepository<DiningTable, Long> {

    Optional<DiningTable> findByTableNumber(Integer tableNumber);

    List<DiningTable> findAllByOrderByTableNumberAsc();
}
