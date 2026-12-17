CREATE TABLE IF NOT EXISTS etf_ranking_history (
  trade_date date NOT NULL,
  ticker varchar(20) NOT NULL,
  position smallint NOT NULL CHECK (position > 0),
  score smallint NOT NULL CHECK (score BETWEEN 0 AND 90),
  rsi smallint NOT NULL,
  flow smallint NOT NULL,
  trend smallint NOT NULL,
  stoch smallint NOT NULL,
  dmi smallint NOT NULL,
  CHECK (score = rsi + flow + trend + stoch + dmi),
  PRIMARY KEY (trade_date, ticker)
);
CREATE TEMP TABLE ranks (LIKE etf_ranking_history INCLUDING ALL) ON COMMIT DROP;
CREATE TEMP TABLE arrows (LIKE etf_rotation_history INCLUDING ALL) ON COMMIT DROP;
