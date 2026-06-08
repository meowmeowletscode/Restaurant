package com.orderup.pos.service;

import com.orderup.pos.dto.*;
import com.orderup.pos.entity.MenuCategory;
import com.orderup.pos.entity.MenuItem;
import com.orderup.pos.exception.BadRequestException;
import com.orderup.pos.exception.ResourceNotFoundException;
import com.orderup.pos.repository.MenuCategoryRepository;
import com.orderup.pos.repository.MenuItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MenuAdminService {

    private final MenuCategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;

    public MenuAdminService(MenuCategoryRepository categoryRepository, MenuItemRepository menuItemRepository) {
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional(readOnly = true)
    public List<MenuCategoryDto> listCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(c -> new MenuCategoryDto(c.getId(), c.getName()))
                .toList();
    }

    public MenuCategoryDto createCategory(CreateCategoryRequest request) {
        categoryRepository.findByNameIgnoreCase(request.name().trim())
                .ifPresent(c -> { throw new BadRequestException("Category already exists: " + request.name()); });

        MenuCategory saved = categoryRepository.save(MenuCategory.builder()
                .name(request.name().trim())
                .build());
        return new MenuCategoryDto(saved.getId(), saved.getName());
    }

    public MenuCategoryDto updateCategory(Long id, UpdateCategoryRequest request) {
        MenuCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));

        String name = request.name().trim();
        categoryRepository.findByNameIgnoreCase(name)
                .filter(c -> !c.getId().equals(id))
                .ifPresent(c -> { throw new BadRequestException("Category already exists: " + name); });

        category.setName(name);
        return new MenuCategoryDto(category.getId(), categoryRepository.save(category).getName());
    }

    public void deleteCategory(Long id) {
        MenuCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));

        long itemCount = menuItemRepository.countByCategoryId(id);
        if (itemCount > 0) {
            throw new BadRequestException(
                    "Cannot delete \"" + category.getName() + "\" — " + itemCount + " menu item(s) still use this category"
            );
        }

        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public List<AdminMenuItemDto> listAllItems() {
        return menuItemRepository.findAllByOrderByNameAsc().stream()
                .map(this::toAdminDto)
                .toList();
    }

    public AdminMenuItemDto createItem(CreateMenuItemRequest request) {
        MenuCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));

        MenuItem saved = menuItemRepository.save(MenuItem.builder()
                .name(request.name().trim())
                .price(request.price())
                .category(category)
                .available(true)
                .build());
        return toAdminDto(saved);
    }

    public AdminMenuItemDto updateItem(Long id, UpdateMenuItemRequest request) {
        MenuItem item = menuItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found: " + id));

        if (request.name() != null && !request.name().isBlank()) {
            item.setName(request.name().trim());
        }
        if (request.price() != null) {
            item.setPrice(request.price());
        }
        if (request.categoryId() != null) {
            MenuCategory category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));
            item.setCategory(category);
        }
        if (request.available() != null) {
            item.setAvailable(request.available());
        }

        return toAdminDto(menuItemRepository.save(item));
    }

    public AdminMenuItemDto deactivateItem(Long id) {
        return updateItem(id, new UpdateMenuItemRequest(null, null, null, false));
    }

    private AdminMenuItemDto toAdminDto(MenuItem item) {
        return new AdminMenuItemDto(
                item.getId(),
                item.getName(),
                item.getPrice(),
                item.getCategory().getId(),
                item.getCategory().getName(),
                item.getAvailable()
        );
    }
}
