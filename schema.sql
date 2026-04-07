-- MySQL Database Schema for Order Tracking System

CREATE DATABASE IF NOT EXISTS order_tracking_db;
USE order_tracking_db;

-- Users Table
CREATE TABLE IF NOT EXISTS users (
  user_id INT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) UNIQUE NOT NULL,
  password VARCHAR(255) NOT NULL,
  email VARCHAR(100) UNIQUE NOT NULL,
  user_type ENUM('ADMIN', 'CUSTOMER') NOT NULL,
  full_name VARCHAR(100),
  phone VARCHAR(15),
  address TEXT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  is_active BOOLEAN DEFAULT TRUE
);

-- Orders Table
CREATE TABLE IF NOT EXISTS orders (
  order_id INT PRIMARY KEY AUTO_INCREMENT,
  customer_id INT NOT NULL,
  order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  estimated_delivery DATETIME,
  actual_delivery DATETIME,
  total_amount DECIMAL(10, 2),
  payment_status VARCHAR(50),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (customer_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- Order Status Table
CREATE TABLE IF NOT EXISTS order_status (
  status_id INT PRIMARY KEY AUTO_INCREMENT,
  order_id INT NOT NULL,
  status ENUM('ORDERED', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED') NOT NULL,
  location VARCHAR(255),
  description TEXT,
  timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_by INT,
  FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
  FOREIGN KEY (updated_by) REFERENCES users(user_id)
);

-- Order Items Table
CREATE TABLE IF NOT EXISTS order_items (
  item_id INT PRIMARY KEY AUTO_INCREMENT,
  order_id INT NOT NULL,
  product_name VARCHAR(255) NOT NULL,
  quantity INT NOT NULL,
  price DECIMAL(10, 2) NOT NULL,
  subtotal DECIMAL(10, 2),
  FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE
);

-- Notifications Table
CREATE TABLE IF NOT EXISTS notifications (
  notification_id INT PRIMARY KEY AUTO_INCREMENT,
  order_id INT NOT NULL,
  user_id INT NOT NULL,
  message TEXT NOT NULL,
  notification_type ENUM('EMAIL', 'SMS', 'IN_APP') NOT NULL,
  is_sent BOOLEAN DEFAULT FALSE,
  sent_at TIMESTAMP NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- Audit Log Table
CREATE TABLE IF NOT EXISTS audit_log (
  log_id INT PRIMARY KEY AUTO_INCREMENT,
  user_id INT,
  action VARCHAR(255) NOT NULL,
  entity_type VARCHAR(100),
  entity_id INT,
  old_value TEXT,
  new_value TEXT,
  ip_address VARCHAR(45),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL
);

-- Insert Default Admin User
INSERT INTO users (username, password, email, user_type, full_name, phone, is_active) 
VALUES ('admin', MD5('admin@123'), 'admin@ordertrack.com', 'ADMIN', 'Admin User', '9999999999', TRUE);

-- Insert Sample Customer
INSERT INTO users (username, password, email, user_type, full_name, phone, address, is_active) 
VALUES ('customer1', MD5('password123'), 'customer1@example.com', 'CUSTOMER', 'John Doe', '8888888888', '123 Main St, City', TRUE);

-- Insert Sample Orders
INSERT INTO orders (customer_id, estimated_delivery, total_amount, payment_status) 
VALUES (2, DATE_ADD(NOW(), INTERVAL 5 DAY), 1500.00, 'PAID');

INSERT INTO orders (customer_id, estimated_delivery, total_amount, payment_status) 
VALUES (2, DATE_ADD(NOW(), INTERVAL 3 DAY), 2500.00, 'PAID');

-- Insert Sample Order Status
INSERT INTO order_status (order_id, status, location, description, updated_by) 
VALUES (1, 'ORDERED', 'Warehouse', 'Order received and confirmed', 1);

INSERT INTO order_status (order_id, status, location, description, updated_by) 
VALUES (1, 'SHIPPED', 'Distribution Center', 'Package shipped to regional center', 1);

INSERT INTO order_status (order_id, status, location, description, updated_by) 
VALUES (2, 'ORDERED', 'Warehouse', 'Order received and confirmed', 1);

-- Insert Sample Order Items
INSERT INTO order_items (order_id, product_name, quantity, price, subtotal) 
VALUES (1, 'Laptop', 1, 1500.00, 1500.00);

INSERT INTO order_items (order_id, product_name, quantity, price, subtotal) 
VALUES (2, 'Mobile Phone', 1, 2500.00, 2500.00);

-- Create Indexes for Performance
CREATE INDEX idx_user_username ON users(username);
CREATE INDEX idx_order_customer ON orders(customer_id);
CREATE INDEX idx_status_order ON order_status(order_id);
CREATE INDEX idx_notification_user ON notifications(user_id);

-- Create View for Current Order Status
CREATE VIEW current_order_status AS
SELECT 
  o.order_id,
  o.customer_id,
  o.order_date,
  o.estimated_delivery,
  os.status,
  os.location,
  os.description,
  os.timestamp,
  u.username,
  u.email,
  u.phone
FROM orders o
LEFT JOIN (
  SELECT order_id, status, location, description, timestamp
  FROM order_status
  WHERE status_id = (
    SELECT MAX(status_id) FROM order_status os2 WHERE os2.order_id = order_status.order_id
  )
) os ON o.order_id = os.order_id
LEFT JOIN users u ON o.customer_id = u.user_id;