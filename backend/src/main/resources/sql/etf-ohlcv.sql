ALTER TABLE IF EXISTS etf_price ADD COLUMN IF NOT EXISTS open_price numeric(19,4);
ALTER TABLE IF EXISTS etf_price ADD COLUMN IF NOT EXISTS high_price numeric(19,4);
ALTER TABLE IF EXISTS etf_price ADD COLUMN IF NOT EXISTS low_price numeric(19,4);
