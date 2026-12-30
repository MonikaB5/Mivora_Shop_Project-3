-- =====================================================================
-- MivoraShop Migration V2 (NON-DESTRUCTIVE)
-- Preserves ALL existing users, customers, sellers, categories,
-- products (including all Earrings), orders, payments & transactions.
-- =====================================================================

USE mivorashop_db;

-- Helper procedure for idempotent ADD COLUMN in MySQL 8.0
DROP PROCEDURE IF EXISTS add_col_if_missing;
DELIMITER $$
CREATE PROCEDURE add_col_if_missing(
    IN tbl VARCHAR(64),
    IN col VARCHAR(64),
    IN col_def TEXT
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND COLUMN_NAME = col
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE `', tbl, '` ADD COLUMN `', col, '` ', col_def);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

-- 1. Add parent_category grouping to categories
CALL add_col_if_missing('categories', 'parent_category', "VARCHAR(100) NULL DEFAULT 'Kitchen & Living'");

-- 2. Add discounted_price, sizes, colors to products
CALL add_col_if_missing('products', 'discounted_price', 'DECIMAL(12,2) NULL AFTER price');
CALL add_col_if_missing('products', 'sizes', 'VARCHAR(255) NULL AFTER low_stock_threshold');
CALL add_col_if_missing('products', 'colors', 'VARCHAR(255) NULL AFTER sizes');

-- 3. Create product_images table for multiple product images per product
CREATE TABLE IF NOT EXISTS product_images (
    id BIGINT NOT NULL AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_product_images_product (product_id, sort_order),
    CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Clean up helper procedure
DROP PROCEDURE IF EXISTS add_col_if_missing;

-- 4. Update parent_category for existing 12 categories (safe UPDATE only)
UPDATE categories SET parent_category = 'Jewellery and Accessories'
WHERE name IN ('Earrings', 'Bangles', 'Bracelets', 'Rings', 'Necklaces', 'Hair Accessories');

UPDATE categories SET parent_category = 'Kitchen & Living'
WHERE name IN ('Kitchen Utensils', 'Ladles', 'Spoons', 'Kitchen Tools', 'Home Essentials', 'Storage Accessories');

-- 5. Backfill primary product image into product_images if not already present
INSERT INTO product_images (product_id, image_url, sort_order)
SELECT p.id, p.image_url, 0
FROM products p
WHERE p.image_url IS NOT NULL AND p.image_url <> ''
  AND NOT EXISTS (
      SELECT 1 FROM product_images pi WHERE pi.product_id = p.id
  );
