-- Dynamic Pricing E-Commerce System — Database Schema

CREATE DATABASE IF NOT EXISTS dynamic_pricing_db;
USE dynamic_pricing_db;

-- Master product table
CREATE TABLE IF NOT EXISTS products (
    product_id      INT PRIMARY KEY AUTO_INCREMENT,
    name            VARCHAR(100) NOT NULL,
    base_price      DOUBLE NOT NULL,       -- reference/list price
    inventory       INT NOT NULL,          -- current stock (Q)
    elasticity      DOUBLE NOT NULL,       -- price sensitivity of demand (0.0 - 1.0)
    min_price       DOUBLE NOT NULL,       -- floor price (never go below cost)
    max_price       DOUBLE NOT NULL        -- ceiling price (market cap)
);

-- Historical / forecasted base demand per period, used by the DP model
CREATE TABLE IF NOT EXISTS demand_forecast (
    forecast_id     INT PRIMARY KEY AUTO_INCREMENT,
    product_id      INT NOT NULL,
    period          INT NOT NULL,          -- time slot index (0 .. T-1), e.g. day number
    base_demand     INT NOT NULL,          -- expected units demanded at base_price
    FOREIGN KEY (product_id) REFERENCES products(product_id)
);

-- Output of the pricing engine: the chosen optimal price for each period
CREATE TABLE IF NOT EXISTS pricing_log (
    log_id          INT PRIMARY KEY AUTO_INCREMENT,
    product_id      INT NOT NULL,
    period          INT NOT NULL,
    chosen_price    DOUBLE NOT NULL,
    units_sold      INT NOT NULL,
    revenue         DOUBLE NOT NULL,
    inventory_left  INT NOT NULL,
    generated_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (product_id) REFERENCES products(product_id)
);
