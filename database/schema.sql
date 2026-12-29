-- BazaarTable Restaurant Database Schema (MySQL 8+)
CREATE DATABASE IF NOT EXISTS bazaartable_db;
USE bazaartable_db;

-- 1. Customers & Staff Table (Login, Register & Visit Tracking)
CREATE TABLE IF NOT EXISTS customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('CUSTOMER', 'ADMIN', 'STAFF', 'KITCHEN') DEFAULT 'CUSTOMER',
    visit_count INT DEFAULT 1,
    last_visit_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    marketing_opt_in BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 2. Saved Delivery Addresses
CREATE TABLE IF NOT EXISTS addresses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    label VARCHAR(50) NOT NULL,
    address_line VARCHAR(255) NOT NULL,
    city VARCHAR(80) DEFAULT 'Pune',
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE
);

-- 3. Menu Items
CREATE TABLE IF NOT EXISTS menu_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    category VARCHAR(80) NOT NULL,
    diet ENUM('VEG', 'NONVEG') NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    discount_price DECIMAL(10, 2) NULL,
    available BOOLEAN DEFAULT TRUE,
    description TEXT,
    image_url VARCHAR(500)
);

-- 4. Orders Table
CREATE TABLE IF NOT EXISTS orders (
    id VARCHAR(30) PRIMARY KEY,
    customer_id BIGINT NULL,
    table_or_address VARCHAR(200) NOT NULL,
    cooking_note VARCHAR(255),
    payment_method ENUM('SANDBOX_ONLINE', 'COD') DEFAULT 'COD',
    payment_status ENUM('PENDING', 'PAID', 'FAILED') DEFAULT 'PENDING',
    transaction_ref VARCHAR(100),
    total_amount DECIMAL(10, 2) NOT NULL,
    status ENUM('PLACED', 'ACCEPTED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED') DEFAULT 'PLACED',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL
);

-- 5. Order Items
CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id VARCHAR(30) NOT NULL,
    dish_name VARCHAR(150) NOT NULL,
    qty INT NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);

-- 6. Table Reservations
CREATE TABLE IF NOT EXISTS reservations (
    id VARCHAR(30) PRIMARY KEY,
    customer_id BIGINT NULL,
    guest_name VARCHAR(120) NOT NULL,
    table_name VARCHAR(40) NOT NULL,
    res_date DATE NOT NULL,
    time_slot VARCHAR(20) NOT NULL,
    guests INT NOT NULL,
    special_note VARCHAR(255),
    status ENUM('CONFIRMED', 'CANCELLED') DEFAULT 'CONFIRMED',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL
);

-- 7. Contact Messages
CREATE TABLE IF NOT EXISTS contact_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    subject VARCHAR(160),
    message TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 8. Automated Re-engagement Message Templates
CREATE TABLE IF NOT EXISTS campaign_templates (
    id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    inactive_days_trigger INT NOT NULL,
    channel ENUM('WHATSAPP', 'SMS', 'EMAIL') DEFAULT 'WHATSAPP',
    message_text TEXT NOT NULL,
    promo_code VARCHAR(30) NULL,
    active BOOLEAN DEFAULT TRUE
);

-- 9. Log of Sent Automated Messages
CREATE TABLE IF NOT EXISTS message_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    template_id INT NOT NULL,
    sent_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    status ENUM('SENT', 'FAILED') DEFAULT 'SENT',
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    FOREIGN KEY (template_id) REFERENCES campaign_templates(id) ON DELETE CASCADE
);

-- Default Message Templates
INSERT INTO campaign_templates (title, inactive_days_trigger, channel, message_text, promo_code) VALUES
('7-Day Chef Special', 7, 'WHATSAPP', 'Hey {name}! Miss kar rahe ho? Aaj try karo hamara Chef Special Royal Butter Chicken Bowl at BazaarTable!', NULL),
('15-Day Comeback Offer', 15, 'WHATSAPP', 'We miss you, {name}! Agli order par code TASTE10 lagao aur pao 10% OFF. Order now at BazaarTable!', 'TASTE10'),
('30-Day New Menu Alert', 30, 'EMAIL', 'Hi {name}, BazaarTable mein naye Italian & Chinese dishes add hue hain! Is weekend table book karo ya ghar par mangwao.', 'FEAST150');