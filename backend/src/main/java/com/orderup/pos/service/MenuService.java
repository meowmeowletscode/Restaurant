package com.orderup.pos.service;

import com.orderup.pos.dto.MenuItemDto;
import com.orderup.pos.entity.MenuItem;
import com.orderup.pos.repository.MenuItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class MenuService {

    private final MenuItemRepository menuItemRepository;

    public MenuService(MenuItemRepository menuItemRepository) {
        this.menuItemRepository = menuItemRepository;
    }

    public List<MenuItemDto> listAvailableItems() {
        return menuItemRepository.findByAvailableTrueOrderByNameAsc().stream()
                .map(this::toDto)
                .toList();
    }

    private MenuItemDto toDto(MenuItem item) {
        return new MenuItemDto(
                item.getId(),
                item.getName(),
                item.getPrice(),
                item.getCategory().getName()
        );
    }
}
