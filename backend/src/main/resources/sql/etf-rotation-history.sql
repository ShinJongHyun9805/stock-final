-- 미국 거래일별 일간 바로미터 화살표. 여러 ETF가 속한 그룹의 티커는 지도 순으로 쉼표로 구분한다.
CREATE TABLE IF NOT EXISTS etf_rotation_history (
    trade_date DATE PRIMARY KEY,
    from_ticker VARCHAR(255) NOT NULL,
    to_ticker VARCHAR(255) NOT NULL,
    from_sector VARCHAR(80) NOT NULL,
    to_sector VARCHAR(80) NOT NULL,
    from_change_rate NUMERIC(24, 12) NOT NULL,
    to_change_rate NUMERIC(24, 12) NOT NULL,
    from_trading_value NUMERIC(36, 4) NOT NULL,
    to_trading_value NUMERIC(36, 4) NOT NULL,
    from_trading_value_growth NUMERIC(30, 12) NOT NULL,
    to_trading_value_growth NUMERIC(30, 12) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
