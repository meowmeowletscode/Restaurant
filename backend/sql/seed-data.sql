-- OrderUp POS — mock seed data for MySQL
-- Run in MySQL Workbench against database: orderup

USE orderup;

-- ---------------------------------------------------------------------------
-- OPTIONAL: wipe existing data and start fresh
-- (Uncomment only if you want to reset tables, orders, and menu)
-- ---------------------------------------------------------------------------
-- SET FOREIGN_KEY_CHECKS = 0;
-- TRUNCATE TABLE payments;
-- TRUNCATE TABLE order_items;
-- TRUNCATE TABLE orders;
-- TRUNCATE TABLE menu_items;
-- TRUNCATE TABLE menu_categories;
-- TRUNCATE TABLE dining_tables;
-- SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------------
-- 1) Dining tables (8 tables, all FREE)
-- ---------------------------------------------------------------------------
INSERT INTO dining_tables (id, table_number, status) VALUES
  (1, 1, 'FREE'),
  (2, 2, 'FREE'),
  (3, 3, 'FREE'),
  (4, 4, 'FREE'),
  (5, 5, 'FREE'),
  (6, 6, 'FREE'),
  (7, 7, 'FREE'),
  (8, 8, 'FREE')
ON DUPLICATE KEY UPDATE
  table_number = VALUES(table_number),
  status = VALUES(status);

-- ---------------------------------------------------------------------------
-- 2) Menu categories
-- ---------------------------------------------------------------------------
INSERT INTO menu_categories (id, name) VALUES
  (1, 'Drinks'),
  (2, 'Food'),
  (3, 'Desserts')
ON DUPLICATE KEY UPDATE
  name = VALUES(name);

-- ---------------------------------------------------------------------------
-- 3) Menu items
-- category_id: 1 = Drinks, 2 = Food, 3 = Desserts
-- available: 1 = shown on POS, 0 = hidden
-- ---------------------------------------------------------------------------
INSERT INTO menu_items (id, name, price, category_id, available) VALUES
  (1, 'Espresso',         3.50, 1, 1),
  (2, 'Cappuccino',       4.50, 1, 1),
  (3, 'Latte',            4.75, 1, 1),
  (4, 'Iced Americano',   4.00, 1, 1),
  (5, 'Avocado Toast',    9.50, 2, 1),
  (6, 'Club Sandwich',   11.00, 2, 1),
  (7, 'Caesar Salad',    10.50, 2, 1),
  (8, 'Almond Croissant', 4.25, 3, 1),
  (9, 'Chocolate Cake',   6.00, 3, 1)
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  price = VALUES(price),
  category_id = VALUES(category_id),
  available = VALUES(available);

-- Reset auto-increment counters (optional, keeps next id clean)
ALTER TABLE dining_tables AUTO_INCREMENT = 9;
ALTER TABLE menu_categories AUTO_INCREMENT = 4;
ALTER TABLE menu_items AUTO_INCREMENT = 10;

-- Verify
SELECT 'dining_tables' AS tbl, COUNT(*) AS rows FROM dining_tables
UNION ALL SELECT 'menu_categories', COUNT(*) FROM menu_categories
UNION ALL SELECT 'menu_items', COUNT(*) FROM menu_items;
