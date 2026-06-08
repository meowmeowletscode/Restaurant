package com.orderup.pos.config;

import com.orderup.pos.entity.*;
import com.orderup.pos.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedData(
            DiningTableRepository tableRepository,
            MenuCategoryRepository categoryRepository,
            MenuItemRepository menuItemRepository
    ) {
        return args -> {
            if (tableRepository.count() > 0) {
                return;
            }

            for (int i = 1; i <= 8; i++) {
                tableRepository.save(DiningTable.builder()
                        .tableNumber(i)
                        .status(TableStatus.FREE)
                        .build());
            }

            MenuCategory drinks = categoryRepository.save(MenuCategory.builder().name("Drinks").build());
            MenuCategory food = categoryRepository.save(MenuCategory.builder().name("Food").build());
            MenuCategory desserts = categoryRepository.save(MenuCategory.builder().name("Desserts").build());

            menuItemRepository.saveAll(java.util.List.of(
                    item("Espresso", "3.50", drinks),
                    item("Cappuccino", "4.50", drinks),
                    item("Latte", "4.75", drinks),
                    item("Iced Americano", "4.00", drinks),
                    item("Avocado Toast", "9.50", food),
                    item("Club Sandwich", "11.00", food),
                    item("Caesar Salad", "10.50", food),
                    item("Almond Croissant", "4.25", desserts),
                    item("Chocolate Cake", "6.00", desserts)
            ));
        };
    }

    private MenuItem item(String name, String price, MenuCategory category) {
        return MenuItem.builder()
                .name(name)
                .price(new BigDecimal(price))
                .category(category)
                .available(true)
                .build();
    }
}
