CREATE DATABASE IF NOT EXISTS asrs_warehouse;
USE asrs_warehouse;
SET FOREIGN_KEY_CHECKS=0;
DROP TABLE IF EXISTS picking_logs, lift_trips, order_items, orders, inventory, storage_bins, warehouse_tiers, products, customers;
SET FOREIGN_KEY_CHECKS=1;

CREATE TABLE customers(customer_id BIGINT PRIMARY KEY AUTO_INCREMENT, customer_name VARCHAR(100) NOT NULL, email VARCHAR(150) NOT NULL UNIQUE, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE warehouse_tiers(tier_id INT PRIMARY KEY, tier_name VARCHAR(30) NOT NULL UNIQUE, CHECK(tier_id BETWEEN 1 AND 20));
CREATE TABLE storage_bins(bin_id BIGINT PRIMARY KEY AUTO_INCREMENT, bin_code VARCHAR(30) NOT NULL UNIQUE, tier_id INT NOT NULL, max_units INT NOT NULL DEFAULT 100, FOREIGN KEY(tier_id) REFERENCES warehouse_tiers(tier_id), CHECK(max_units>0));
CREATE TABLE products(product_id BIGINT PRIMARY KEY AUTO_INCREMENT, sku VARCHAR(40) NOT NULL UNIQUE, product_name VARCHAR(120) NOT NULL, unit_weight_kg DECIMAL(10,2) NOT NULL, CHECK(unit_weight_kg>0));
CREATE TABLE inventory(inventory_id BIGINT PRIMARY KEY AUTO_INCREMENT, product_id BIGINT NOT NULL, bin_id BIGINT NOT NULL, quantity INT NOT NULL DEFAULT 0, UNIQUE(product_id,bin_id), FOREIGN KEY(product_id) REFERENCES products(product_id), FOREIGN KEY(bin_id) REFERENCES storage_bins(bin_id), CHECK(quantity>=0));
CREATE TABLE orders(order_id BIGINT PRIMARY KEY AUTO_INCREMENT, order_number VARCHAR(30) NOT NULL UNIQUE, customer_id BIGINT NOT NULL, status ENUM('PENDING','PROCESSING','PARTIALLY_FULFILLED','FULFILLED','ON_HOLD') NOT NULL DEFAULT 'PENDING', created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, fulfilled_at TIMESTAMP NULL, FOREIGN KEY(customer_id) REFERENCES customers(customer_id));
CREATE TABLE order_items(order_item_id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL, product_id BIGINT NOT NULL, requested_quantity INT NOT NULL, picked_quantity INT NOT NULL DEFAULT 0, UNIQUE(order_id,product_id), FOREIGN KEY(order_id) REFERENCES orders(order_id), FOREIGN KEY(product_id) REFERENCES products(product_id), CHECK(requested_quantity>0), CHECK(picked_quantity>=0 AND picked_quantity<=requested_quantity));
CREATE TABLE lift_trips(trip_id BIGINT PRIMARY KEY AUTO_INCREMENT, algorithm VARCHAR(20) NOT NULL, movement_sequence VARCHAR(255) NOT NULL, total_movement INT NOT NULL, total_units INT NOT NULL, total_weight_kg DECIMAL(10,2) NOT NULL, status ENUM('COMPLETED','FAILED') NOT NULL, started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, completed_at TIMESTAMP NULL);
CREATE TABLE picking_logs(picking_log_id BIGINT PRIMARY KEY AUTO_INCREMENT, trip_id BIGINT NOT NULL, order_item_id BIGINT NOT NULL, bin_id BIGINT NOT NULL, picked_quantity INT NOT NULL, picked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY(trip_id) REFERENCES lift_trips(trip_id), FOREIGN KEY(order_item_id) REFERENCES order_items(order_item_id), FOREIGN KEY(bin_id) REFERENCES storage_bins(bin_id), CHECK(picked_quantity>0));
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_inventory_product ON inventory(product_id);
