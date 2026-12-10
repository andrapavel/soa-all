-- Sample data, loaded on every startup after Hibernate creates the schema
-- (spring.jpa.defer-datasource-initialization + spring.sql.init.mode=always).
-- INSERT IGNORE keeps it idempotent.

INSERT IGNORE INTO sneaker_store (sneaker_store_id, sneaker_store_name, sneaker_store_address, sneaker_store_description, sneaker_store_rating) VALUES
('store001', 'Sole Society',   'Str. Memorandumului 12, Cluj-Napoca', 'Classic runners and everyday sneakers from the biggest brands.', 4.7),
('store002', 'Kicks Corner',   'Bd. Eroilor 5, Cluj-Napoca',          'Limited releases, collabs and retro basketball shoes.',          4.5),
('store003', 'Urban Step',     'Str. Horea 30, Cluj-Napoca',          'Streetwear-focused store with skate and lifestyle sneakers.',    4.2);

INSERT IGNORE INTO sneaker (sneaker_id, sneaker_brand, sneaker_name, sneaker_price, sneaker_size, pairs_available, is_in_stock) VALUES
('sneaker001', 'Nike',        'Air Max 97',          180.00, 42.0, 5,  1),
('sneaker002', 'Nike',        'Air Force 1 ''07',    110.00, 43.0, 12, 1),
('sneaker003', 'Adidas',      'Ultraboost 22',       190.00, 41.0, 3,  1),
('sneaker004', 'New Balance', '550',                 120.00, 42.5, 0,  0),
('sneaker005', 'Jordan',      'Air Jordan 1 High',   200.00, 44.0, 2,  1),
('sneaker006', 'Jordan',      'Air Jordan 4 Retro',  210.00, 43.0, 1,  1),
('sneaker007', 'Nike',        'Dunk Low Panda',      115.00, 42.0, 0,  0),
('sneaker008', 'Adidas',      'Forum Low',           100.00, 41.5, 7,  1),
('sneaker009', 'Vans',        'Old Skool',            70.00, 42.0, 15, 1),
('sneaker010', 'Converse',    'Chuck 70 Hi',          85.00, 43.0, 9,  1),
('sneaker011', 'Nike',        'SB Dunk Low',         130.00, 44.0, 4,  1),
('sneaker012', 'Puma',        'Suede Classic',        75.00, 41.0, 6,  1);

INSERT IGNORE INTO sneaker_store_inventory (sneaker_store_sneaker_store_id, inventory_sneaker_id) VALUES
('store001', 'sneaker001'),
('store001', 'sneaker002'),
('store001', 'sneaker003'),
('store001', 'sneaker004'),
('store002', 'sneaker005'),
('store002', 'sneaker006'),
('store002', 'sneaker007'),
('store002', 'sneaker008'),
('store003', 'sneaker009'),
('store003', 'sneaker010'),
('store003', 'sneaker011'),
('store003', 'sneaker012');
