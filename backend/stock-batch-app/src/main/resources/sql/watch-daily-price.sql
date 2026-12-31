CREATE TABLE IF NOT EXISTS watch_daily_price (
    stock_symbol varchar(20) NOT NULL REFERENCES stock_ticker(symbol),
    trade_date date NOT NULL,
    open_price numeric NOT NULL CHECK (open_price > 0),
    high_price numeric NOT NULL,
    low_price numeric NOT NULL CHECK (low_price > 0),
    close_price numeric NOT NULL CHECK (close_price > 0),
    volume bigint NOT NULL CHECK (volume >= 0),
    estimated_turnover numeric GENERATED ALWAYS AS (close_price * volume) STORED,
    currency varchar(3) NOT NULL CHECK (currency = 'USD'),
    collected_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (stock_symbol, trade_date),
    CHECK (high_price >= greatest(open_price, close_price) AND low_price <= least(open_price, close_price))
);
