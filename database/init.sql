CREATE DATABASE IF NOT EXISTS user_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS product_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS order_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'user_app'@'%' IDENTIFIED BY 'replace-with-user-password';
CREATE USER IF NOT EXISTS 'product_app'@'%' IDENTIFIED BY 'replace-with-product-password';
CREATE USER IF NOT EXISTS 'order_app'@'%' IDENTIFIED BY 'replace-with-order-password';

GRANT ALL PRIVILEGES ON user_db.* TO 'user_app'@'%';
GRANT ALL PRIVILEGES ON product_db.* TO 'product_app'@'%';
GRANT ALL PRIVILEGES ON order_db.* TO 'order_app'@'%';

FLUSH PRIVILEGES;
