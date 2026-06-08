package com.orderup.pos.controller;

import com.orderup.pos.dto.*;
import com.orderup.pos.service.MenuAdminService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class MenuAdminController {

    private final MenuAdminService menuAdminService;

    public MenuAdminController(MenuAdminService menuAdminService) {
        this.menuAdminService = menuAdminService;
    }

    @GetMapping("/categories")
    public List<MenuCategoryDto> listCategories() {
        return menuAdminService.listCategories();
    }

    @PostMapping("/categories")
    public MenuCategoryDto createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        return menuAdminService.createCategory(request);
    }

    @PutMapping("/categories/{id}")
    public MenuCategoryDto updateCategory(@PathVariable Long id, @Valid @RequestBody UpdateCategoryRequest request) {
        return menuAdminService.updateCategory(id, request);
    }

    @PostMapping("/categories/{id}/delete")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        menuAdminService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/menu")
    public List<AdminMenuItemDto> listAllMenuItems() {
        return menuAdminService.listAllItems();
    }

    @PostMapping("/menu")
    public AdminMenuItemDto createMenuItem(@Valid @RequestBody CreateMenuItemRequest request) {
        return menuAdminService.createItem(request);
    }

    @PutMapping("/menu/{id}")
    public AdminMenuItemDto updateMenuItem(@PathVariable Long id, @RequestBody UpdateMenuItemRequest request) {
        return menuAdminService.updateItem(id, request);
    }

    @DeleteMapping("/menu/{id}")
    public AdminMenuItemDto deactivateMenuItem(@PathVariable Long id) {
        return menuAdminService.deactivateItem(id);
    }
}
