INSERT INTO categories (name)
VALUES ('Electronics'),
       ('Fashion'),
       ('Home & Kitchen'),
       ('Books'),
       ('Sports & Fitness');

INSERT INTO products (name, price, description, category_id)
VALUES ('boAt Rockerz 450 Bluetooth Headphones', 1499.00,
        'Wireless over-ear headphones with 40mm drivers, up to 15 hours of playback and soft padded ear cushions.',
        (SELECT id FROM categories WHERE name = 'Electronics')),

       ('Redmi Power Bank 20000mAh', 1899.00,
        'Dual-output 18W fast-charging power bank with a USB-C input and a slim, durable body.',
        (SELECT id FROM categories WHERE name = 'Electronics')),

       ('Levi''s 511 Slim Fit Jeans', 2799.00,
        'Mid-rise slim fit jeans in stretch denim. Comfortable for everyday wear.',
        (SELECT id FROM categories WHERE name = 'Fashion')),

       ('Puma Men''s Round Neck T-Shirt', 799.00,
        'Regular fit cotton t-shirt with a printed logo and a breathable, soft fabric.',
        (SELECT id FROM categories WHERE name = 'Fashion')),

       ('Prestige Svachh 5L Pressure Cooker', 2450.00,
        'Hard-anodised outer lid pressure cooker with a gasket-release system and a deep-lock lid for safe cooking.',
        (SELECT id FROM categories WHERE name = 'Home & Kitchen')),

       ('Milton Thermosteel 1L Water Bottle', 749.00,
        'Double-wall vacuum insulated stainless steel bottle that keeps drinks hot or cold for up to 24 hours.',
        (SELECT id FROM categories WHERE name = 'Home & Kitchen')),

       ('Atomic Habits by James Clear', 499.00,
        'A practical guide to building good habits and breaking bad ones through small, consistent changes.',
        (SELECT id FROM categories WHERE name = 'Books')),

       ('The Psychology of Money by Morgan Housel', 399.00,
        'Timeless lessons on wealth, greed and happiness, told through short stories about how people think about money.',
        (SELECT id FROM categories WHERE name = 'Books')),

       ('Cosco Hi-Grip Yoga Mat 6mm', 899.00,
        'Anti-slip, 6mm thick yoga mat with a carry strap. Suitable for yoga, stretching and floor workouts.',
        (SELECT id FROM categories WHERE name = 'Sports & Fitness')),

       ('Nivia Storm Football (Size 5)', 649.00,
        'Machine-stitched synthetic leather football with a rubberised bladder, built for regular turf and ground play.',
        (SELECT id FROM categories WHERE name = 'Sports & Fitness'));