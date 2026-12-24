USE product_db;

INSERT INTO products
(created_at, description, name, price, quantity, updated_at)
VALUES
(NOW(6), '16GB RAM, 512GB SSD', 'Dell Laptop', 65000.00, 10, NOW(6)),
(NOW(6), '128GB storage smartphone', 'Samsung Galaxy', 25000.00, 15, NOW(6)),
(NOW(6), 'Wireless headphones', 'Sony Headphones', 8500.00, 20, NOW(6));