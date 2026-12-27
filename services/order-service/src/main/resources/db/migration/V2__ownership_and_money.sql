-- Orders get an owner and keep the price and name of what was bought.
-- Money must not be stored in binary floating point.
ALTER TABLE orders ADD COLUMN user_id BIGINT;
ALTER TABLE orders ADD COLUMN unit_price NUMERIC(12, 2);
ALTER TABLE orders ADD COLUMN product_name VARCHAR(255);
ALTER TABLE orders ALTER COLUMN total TYPE NUMERIC(12, 2);
CREATE INDEX idx_orders_user_id ON orders (user_id);
