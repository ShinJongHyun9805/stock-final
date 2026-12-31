BEGIN;
SET LOCAL TIME ZONE 'Asia/Seoul';
CREATE TABLE IF NOT EXISTS public.batch_job (
    job_code varchar(50) PRIMARY KEY,
    job_name varchar(100) NOT NULL,
    cron_expression varchar(100),
    timezone varchar(64),
    use_yn varchar(1) NOT NULL DEFAULT 'N' CHECK (use_yn IN ('Y','N')),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CHECK (use_yn = 'N' OR (cron_expression IS NOT NULL AND timezone IS NOT NULL))
);
INSERT INTO public.batch_job(job_code,job_name,cron_expression,timezone,use_yn) VALUES
    ('WATCH_DAILY_COLLECTION','대표주 일봉 수집','0 5 13,16 * * MON-FRI','America/New_York','N')
ON CONFLICT (job_code) DO NOTHING;

ALTER TABLE public.batch_run DROP CONSTRAINT IF EXISTS batch_run_batch_type_check,
    DROP CONSTRAINT IF EXISTS batch_run_status_check,
    DROP CONSTRAINT IF EXISTS fk_batch_job,
    ADD COLUMN IF NOT EXISTS legacy_watch_run_id bigint;
CREATE UNIQUE INDEX IF NOT EXISTS uk_batch_run_watch_legacy ON public.batch_run(legacy_watch_run_id);
ALTER TABLE public.batch_run
    ADD CONSTRAINT fk_batch_job FOREIGN KEY(batch_type) REFERENCES public.batch_job(job_code),
    ADD CONSTRAINT batch_run_status_check CHECK (status IN
        ('RUNNING','SUCCESS','PARTIAL_FAILED','FAILED','INTERRUPTED','RATE_LIMITED','AUTH_FAILED'));
-- 주식의 식별자는 문자열 티커다. ETF 숫자 ID를 임의로 만들지 않는다.
ALTER TABLE public.batch_run_item ALTER COLUMN target_id DROP NOT NULL,
    DROP CONSTRAINT IF EXISTS fk_batch_item_run,
    DROP CONSTRAINT IF EXISTS batch_item_target_check;
ALTER TABLE public.batch_run_item
    ADD CONSTRAINT fk_batch_item_run FOREIGN KEY(batch_run_id) REFERENCES public.batch_run(batch_run_id),
    ADD CONSTRAINT batch_item_target_check CHECK (target_id IS NOT NULL OR action_status IN ('WATCH_SAVED','WATCH_FAILED') AND action_status IS NOT NULL);

DO $migration$
BEGIN
    IF to_regclass('public.watch_daily_run') IS NULL THEN RETURN; END IF;
    IF EXISTS (SELECT 1 FROM public.watch_daily_run WHERE status='RUNNING') THEN
        RAISE EXCEPTION '대표주 실행을 먼저 종료하세요';
    END IF;
    INSERT INTO public.batch_run(created_at,updated_at,batch_type,failed_count,finished_at,started_at,
        status,success_count,target_date,total_count,legacy_watch_run_id)
    SELECT started_at,coalesce(finished_at,started_at),'WATCH_DAILY_COLLECTION',
        cardinality(string_to_array(failed_symbols,',')),finished_at,started_at,status,completed_count,
        through_date,target_count,run_id FROM public.watch_daily_run ORDER BY run_id;

    INSERT INTO public.batch_run_item(created_at,updated_at,action_status,batch_run_id,status,target_date,target_key)
    SELECT min(p.collected_at),max(p.collected_at),'WATCH_SAVED',r.batch_run_id,'SUCCESS',w.through_date,p.stock_symbol
    FROM public.watch_daily_run w JOIN public.batch_run r ON r.legacy_watch_run_id=w.run_id
    JOIN public.watch_daily_price p ON p.collected_at BETWEEN w.started_at AND w.finished_at
        AND p.trade_date=w.through_date
    GROUP BY r.batch_run_id,w.through_date,p.stock_symbol;

    INSERT INTO public.batch_run_item(created_at,updated_at,action_status,batch_run_id,status,target_date,target_key,message)
    SELECT r.updated_at,r.updated_at,'WATCH_FAILED',r.batch_run_id,'FAILED',w.through_date,s.symbol,w.status
    FROM public.watch_daily_run w JOIN public.batch_run r ON r.legacy_watch_run_id=w.run_id
    CROSS JOIN LATERAL unnest(string_to_array(w.failed_symbols,',')) s(symbol);

    IF EXISTS (SELECT 1 FROM public.batch_run r LEFT JOIN public.batch_run_item i USING(batch_run_id)
        WHERE legacy_watch_run_id IS NOT NULL GROUP BY r.batch_run_id
        HAVING count(*) FILTER (WHERE i.status='SUCCESS') <> r.success_count
            OR count(*) FILTER (WHERE i.status='FAILED') <> r.failed_count) THEN
        RAISE EXCEPTION '이전 실행별 상세 건수가 일치하지 않습니다';
    END IF;
    ALTER TABLE public.watch_daily_run RENAME TO watch_daily_run_archive;
END $migration$;
COMMIT;
