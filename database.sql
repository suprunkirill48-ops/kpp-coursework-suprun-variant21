DROP DATABASE IF EXISTS courier_delivery;

CREATE DATABASE courier_delivery
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE courier_delivery;

CREATE TABLE client (
    client_id         INT AUTO_INCREMENT PRIMARY KEY,
    full_name         VARCHAR(150) NOT NULL,
    phone             VARCHAR(20)  NOT NULL,
    email             VARCHAR(100),
    address           VARCHAR(255),
    registration_date DATE
);

CREATE TABLE courier (
    courier_id     INT AUTO_INCREMENT PRIMARY KEY,
    full_name      VARCHAR(150) NOT NULL,
    phone          VARCHAR(20)  NOT NULL,
    transport_type VARCHAR(50),
    is_available   BOOLEAN      NOT NULL DEFAULT TRUE,
    rating         DECIMAL(3,2)
);

CREATE TABLE shipment (
    shipment_id    INT AUTO_INCREMENT PRIMARY KEY,
    client_id      INT           NOT NULL,
    description    VARCHAR(255)  NOT NULL,
    weight         DECIMAL(8,2)  NOT NULL,
    declared_value DECIMAL(10,2),
    fragile        BOOLEAN       NOT NULL DEFAULT FALSE,
    FOREIGN KEY (client_id) REFERENCES client(client_id)
);

-- Життєвий цикл замовлення (status зберігає ім'я enum OrderStatus):
-- СТВОРЕНО -> ПРИЗНАЧЕНО -> В_ДОРОЗІ -> ДОСТАВЛЕНО
-- CREATED  -> ASSIGNED   -> IN_TRANSIT -> DELIVERED
CREATE TABLE delivery_order (
    order_id            INT AUTO_INCREMENT PRIMARY KEY,
    shipment_id         INT          NOT NULL UNIQUE,
    courier_id          INT          NULL,
    origin_address      VARCHAR(255) NOT NULL,
    destination_address VARCHAR(255) NOT NULL,
    created_at          DATETIME     NOT NULL,
    assigned_at         DATETIME     NULL,
    delivered_at        DATETIME     NULL,
    status              VARCHAR(30)  NOT NULL DEFAULT 'CREATED',
    FOREIGN KEY (shipment_id) REFERENCES shipment(shipment_id),
    FOREIGN KEY (courier_id)  REFERENCES courier(courier_id)
);

INSERT INTO client (full_name, phone, email, address, registration_date) VALUES
('Іваненко Олена Петрівна', '+380501112233', 'olena@example.com', 'м. Полтава, вул. Соборності, 10', '2026-09-01'),
('Коваль Андрій Сергійович', '+380672223344', 'andrii@example.com', 'м. Полтава, вул. Європейська, 15', '2026-09-05'),
('Мельник Ірина Василівна', '+380933334455', 'iryna@example.com', 'м. Полтава, вул. Шевченка, 8', '2026-09-10');

INSERT INTO courier (full_name, phone, transport_type, is_available, rating) VALUES
('Шевчук Дмитро Олегович', '+380504445566', 'Велосипед', TRUE, 4.80),
('Бондаренко Максим Ігорович', '+380675556677', 'Автомобіль', TRUE, 4.50),
('Ткаченко Світлана Юріївна', '+380936667788', 'Скутер', FALSE, 4.20);

INSERT INTO shipment (client_id, description, weight, declared_value, fragile) VALUES
(1, 'Документи',   0.50,  500.00, FALSE),
(2, 'Електроніка', 2.30, 8500.00, TRUE),
(3, 'Книги',       3.00, 1200.00, FALSE),
(1, 'Подарунок',   1.20,  950.00, TRUE);

INSERT INTO delivery_order
    (shipment_id, courier_id, origin_address, destination_address, created_at, assigned_at, delivered_at, status) VALUES
(1, 1, 'м. Полтава, вул. Соборності, 10',   'м. Полтава, вул. Європейська, 20', '2026-10-20 09:00:00', '2026-10-20 09:10:00', '2026-10-20 10:05:00', 'DELIVERED'),
(2, 2, 'м. Полтава, вул. Європейська, 15',  'м. Полтава, вул. Шевченка, 25',    '2026-10-21 11:00:00', '2026-10-21 11:15:00', NULL, 'IN_TRANSIT'),
(3, 1, 'м. Полтава, вул. Шевченка, 8',      'м. Полтава, вул. Соборності, 30',  '2026-10-22 12:00:00', '2026-10-22 12:20:00', NULL, 'ASSIGNED'),
(4, NULL, 'м. Полтава, вул. Соборності, 10', 'м. Полтава, вул. Незалежності, 5', '2026-10-23 14:00:00', NULL, NULL, 'CREATED');
