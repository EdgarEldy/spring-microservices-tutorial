-- Money must not be stored in binary floating point.
ALTER TABLE products ALTER COLUMN unit_price TYPE NUMERIC(12, 2);
