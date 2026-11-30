USE dynamic_pricing_db;

-- Sample product: Wireless Mouse
INSERT INTO products (name, base_price, inventory, elasticity, min_price, max_price)
VALUES ('Wireless Mouse', 1000.0, 50, 0.6, 700.0, 1300.0);

-- Sample 10-day demand forecast for product_id = 1
-- (run SELECT product_id FROM products to confirm the id if it's not 1)
INSERT INTO demand_forecast (product_id, period, base_demand) VALUES
(1, 0, 10),
(1, 1, 12),
(1, 2, 15),
(1, 3, 8),
(1, 4, 6),
(1, 5, 20),
(1, 6, 18),
(1, 7, 5),
(1, 8, 4),
(1, 9, 10);
