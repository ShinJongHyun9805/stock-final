import Link from "next/link";
import { Search, X } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { getEtfStocks } from "@/src/entities/barometer/api";
import type { EtfBarometerItem, EtfStock } from "@/src/entities/barometer/model";

function Composition({ stocks }: { stocks: EtfStock[] }) {
  const date = stocks[0].asOfDate;
  const sameDate = stocks.every(stock => stock.asOfDate === date);
  const total = sameDate && stocks.every(stock => stock.weight != null)
    ? stocks.reduce((sum, stock) => sum + (stock.weight ?? 0), 0)
    : null;
  const maxWeight = Math.max(...stocks.map(stock => stock.weight ?? 0));

  return (
    <div className="tabular-nums">
      <div className="mb-2 rounded-xl bg-[#20312e] px-4 py-3">
        <div className="flex items-center justify-between gap-2 text-sm">
          <span>등록 종목 {stocks.length}개{total != null && " 합산 비중"}</span>
          {total != null && <strong className="text-xl text-emerald-300">{total.toFixed(2)}%</strong>}
        </div>
        {total != null && (
          <div aria-hidden className="my-2 h-1.5 overflow-hidden rounded-full bg-white/10">
            <div className="h-full rounded-full bg-emerald-400" style={{ width: `${total}%` }} />
          </div>
        )}
        <p className="text-xs text-gray-300">{sameDate ? `구성종목 기준일 · ${date}` : "종목별 기준일이 다릅니다."}</p>
      </div>
      <ul className="divide-y divide-white/8">
        {stocks.map(({ symbol, name, weight, asOfDate }) => (
          <li key={symbol} className="flex items-center gap-2 py-1.5 text-sm sm:gap-3">
            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-baseline gap-x-2">
                <span className="font-semibold">{symbol}</span>
                {name !== symbol && <span className="break-all text-xs text-gray-300">{name}</span>}
              </div>
              {!sameDate && <div className="text-xs text-gray-400">{asOfDate}</div>}
            </div>
            <div aria-hidden className="h-1.5 w-1/6 rounded-full sm:w-1/4 bg-white/10">
              {weight != null && <div className="h-full rounded-full bg-emerald-300/80" style={{ width: `${weight / maxWeight * 100}%` }} />}
            </div>
            <span className="w-16 text-right font-medium">{weight == null ? "미확인" : `${weight.toFixed(2)}%`}</span>
            <Link href={`/dashboard?ticker=${encodeURIComponent(symbol)}#stock-analysis-title`} prefetch={false}
              aria-label={`${name} (${symbol}) 대시보드 차트 보기`} title={`${symbol} 차트 보기`}
              className="grid size-8 shrink-0 place-items-center rounded-lg text-gray-400 hover:bg-emerald-400/10 hover:text-emerald-300 focus-visible:outline-emerald-300">
              <Search size={16} aria-hidden />
            </Link>
          </li>
        ))}
      </ul>
    </div>
  );
}

export function EtfStocksDialog({ etf, onDismiss }: { etf: EtfBarometerItem; onDismiss: () => void }) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [stocks, setStocks] = useState<EtfStock[] | "error" | null>(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const modal = dialog.current!;
    modal.showModal();
    return () => modal.close();
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    getEtfStocks(etf.etfId, signal)
      .then(data => { if (!signal.aborted) setStocks(data); })
      .catch(() => { if (!signal.aborted) setStocks("error"); });
    return () => controller.abort();
  }, [etf.etfId, attempt]);

  return (
    <dialog ref={dialog} aria-labelledby="etf-stocks-title" onCancel={onDismiss}
      onClick={event => { if (event.target === event.currentTarget) onDismiss(); }}
      className="m-auto max-h-[90dvh] w-[min(32rem,94vw)] overflow-hidden rounded-2xl border border-white/10 bg-[#171a1d] p-0 text-gray-100 shadow-2xl backdrop:bg-black/65 backdrop:backdrop-blur-sm">
      <div className="flex max-h-[89dvh] flex-col">
        <header className="flex items-start justify-between gap-3 px-5 pt-5 pb-4">
          <div>
            <h2 id="etf-stocks-title" className="text-lg font-semibold">{etf.ticker} 주요 구성종목</h2>
            <p className="mt-1 text-xs text-gray-400">{etf.name}</p>
          </div>
          <button type="button" aria-label="닫기" onClick={onDismiss}
            className="cursor-pointer rounded-full bg-white/5 p-2 hover:bg-white/10"><X size={17} /></button>
        </header>
        <div className="overflow-y-auto overscroll-contain px-5 pb-3">
          {stocks === null ? <p role="status" className="py-12 text-center text-sm">구성종목을 불러오는 중…</p>
            : stocks === "error" ? (
              <div role="alert" className="py-10 text-center text-sm">
                구성종목을 불러오지 못했어요.
                <button type="button" className="mx-auto mt-3 block cursor-pointer rounded-lg bg-white/10 px-3 py-2"
                  onClick={() => { setStocks(null); setAttempt(value => value + 1); }}>다시 시도</button>
              </div>
            ) : stocks.length ? <Composition stocks={stocks} />
            : <p role="status" className="py-10 text-center text-sm text-gray-300">
              {etf.ticker === "IBIT" ? "IBIT는 비트코인을 보유해 구성 주식이 없어요." : "등록된 구성종목이 없어요."}
            </p>}
        </div>
      </div>
    </dialog>
  );
}
