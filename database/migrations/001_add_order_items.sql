-- Migration for order multi-item support.
-- Run once against the order_db database using an administrator account
-- after taking a database backup.

USE order_db;

CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    total_price DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_order_items_order_id (order_id),
    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Existing order columns are no longer mapped by the JPA entity.
-- Make them nullable so JPA can insert multi-item orders without requiring
-- values for the legacy single-product fields.
ALTER TABLE orders MODIFY COLUMN product_id BIGINT NULL;
ALTER TABLE orders MODIFY COLUMN product_name VARCHAR(255) NULL;
ALTER TABLE orders MODIFY COLUMN quantity INT NULL;
ALTER TABLE orders MODIFY COLUMN unit_price DECIMAL(12,2) NULL;

-- Copy existing single-product orders into order_items exactly once.
-- This migration is safe to run again because it checks for an existing item.
INSERT INTO order_items (
    order_id,
    product_id,
    product_name,
    quantity,
    unit_price,
    total_price
)
SELECT
    o.id,
    o.product_id,
    o.product_name,
    o.quantity,
    o.unit_price,
    COALESCE(o.total_price, o.unit_price * o.quantity)
FROM orders o
WHERE o.product_id IS NOT NULL
  AND o.product_name IS NOT NULL
  AND o.quantity IS NOT NULL
  AND o.unit_price IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM order_items oi
      WHERE oi.order_id = o.id
  );
