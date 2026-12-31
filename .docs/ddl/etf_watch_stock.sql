BEGIN;
CREATE TABLE IF NOT EXISTS public.etf_watch_stock (
    etf_id bigint NOT NULL REFERENCES public.etf (etf_id),
    effective_date date NOT NULL,
    display_order smallint NOT NULL CHECK (display_order BETWEEN 1 AND 5),
    stock_symbol varchar(20) NOT NULL REFERENCES public.stock_ticker (symbol),
    selection_source varchar(16) NOT NULL,
    weight numeric(9,6),
    as_of_date date,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (etf_id, effective_date, display_order),
    UNIQUE (etf_id, effective_date, stock_symbol),
    CHECK ((selection_source = 'ETF_STOCK' AND weight IS NOT NULL AND weight > 0 AND weight <= 100
             AND as_of_date IS NOT NULL AND as_of_date <= effective_date)
        OR (selection_source = 'THEME_PROXY' AND weight IS NULL AND as_of_date IS NULL))
);

CREATE INDEX IF NOT EXISTS idx_etf_watch_stock_symbol ON public.etf_watch_stock (stock_symbol);
COMMENT ON TABLE public.etf_watch_stock IS '미국 일봉 감시용 ETF별 대표주 명단 이력';
COMMENT ON COLUMN public.etf_watch_stock.effective_date IS '해당 ETF 명단 적용 시작일';
COMMENT ON COLUMN public.etf_watch_stock.selection_source IS 'ETF_STOCK 저장 비중 기준, THEME_PROXY 테마 관련주';
COMMENT ON COLUMN public.etf_watch_stock.weight IS '선정 당시 저장된 ETF 편입 비중(%), 테마 관련주는 NULL';
COMMENT ON COLUMN public.etf_watch_stock.as_of_date IS '비중 자료의 기준일';
COMMIT;
