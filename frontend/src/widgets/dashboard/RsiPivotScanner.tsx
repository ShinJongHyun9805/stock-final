import { useCallback, useEffect, useRef, useState } from "react";
import type { DailyCandle } from "@/src/entities/dashboard/model";
import { DASHBOARD_PIVOT_WIDTH, DASHBOARD_RSI_SETTINGS } from "@/src/entities/dashboard/rsi-pivot/model";
import type { ScanMarket, ScanMessage, ScanResult } from "@/src/entities/dashboard/rsi-pivot/screener";
import { rsiStateLabel } from "./RsiPivotReadout";

const PAGE_SIZE = 25;
const DATE_FORMAT = new Intl.DateTimeFormat("ko-KR", { dateStyle: "short", timeZone: "UTC" });
const DECIMAL = new Intl.NumberFormat("ko-KR", { maximumFractionDigits: 2 });
const BUTTON = "rounded-md border border-[#353535] bg-[#181818] px-2.5 py-1 text-xs text-gray-200 hover:border-emerald-600 disabled:opacity-40";

interface ScannerProps {
  markets: ReadonlyMap<string, { candles: DailyCandle[] }>;
  names: Readonly<Record<string, string>>;
  onOpenChart: (symbol: string) => void;
}

export function RsiPivotScanner({ markets, names, onOpenChart }: ScannerProps) {
  const worker = useRef<Worker | null>(null);
  const [result, setResult] = useState<ScanResult | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(0);

  useEffect(() => () => worker.current?.terminate(), []);

  const handleScan = useCallback(() => {
    setLoading(true);
    setError("");
    setResult(null);
    setPage(0);
    worker.current?.terminate();
    try {
      const scanner = new Worker(new URL("./rsiPivotScanner.worker.ts", import.meta.url), { type: "module" });
      worker.current = scanner;
      const finish = () => {
        scanner.terminate();
        worker.current = null;
        setLoading(false);
      };
      scanner.onmessage = ({ data }: MessageEvent<ScanMessage>) => {
        if ("result" in data) setResult(data.result);
        else setError(data.error);
        finish();
      };
      scanner.onerror = () => {
        setError("RSI 스크리너를 실행하지 못했습니다.");
        finish();
      };
      const loaded: ScanMarket[] = Array.from(markets, ([symbol, { candles }]) => ({ symbol, name: names[symbol], candles }));
      scanner.postMessage(loaded);
    } catch {
      worker.current?.terminate();
      worker.current = null;
      setError("RSI 스크리너를 실행하지 못했습니다.");
      setLoading(false);
    }
  }, [markets, names]);

  const handleOpenChart = useCallback((event: React.MouseEvent<HTMLButtonElement>) => {
    onOpenChart(event.currentTarget.value);
  }, [onOpenChart]);
  const handlePrevious = useCallback(() => setPage((current) => current - 1), []);
  const handleNext = useCallback(() => setPage((current) => current + 1), []);
  const pageCount = Math.ceil((result?.matches.length ?? 0) / PAGE_SIZE);

  return (
    <details className="border-b border-[#2a2a2a] px-4 py-3 text-xs text-gray-300 sm:px-5">
      <summary className="w-fit cursor-pointer font-semibold text-gray-200 hover:text-white">RSI 종목 스크리너</summary>
      <div className="mt-3 flex flex-wrap items-center gap-2">
        <span>조회한 종목 {markets.size}개</span>
        <button type="button" className={BUTTON} onClick={handleScan} disabled={loading || markets.size === 0}>
          {loading ? "분석 중…" : "스크리닝 실행"}
        </button>
      </div>
      <p className="mt-2 text-gray-400">조회한 종목의 마감 일봉 · RSI {DASHBOARD_RSI_SETTINGS.rsiPeriod} · {DASHBOARD_PIVOT_WIDTH}봉 피벗</p>
      {error && <p role="alert" className="mt-2 text-red-300">{error}</p>}
      {result && (
        <div className="mt-3 space-y-2">
          <p role="status">
            {result.count.toLocaleString("ko-KR")}개 종목 중 {result.matches.length.toLocaleString("ko-KR")}개 신호
            {result.insufficient > 0 && ` · 일봉 부족 ${result.insufficient.toLocaleString("ko-KR")}개`}
          </p>
          {result.matches.length > 0 && (
            <div className="overflow-x-auto rounded-md border border-[#2a2a2a]">
              <table className="w-full whitespace-nowrap text-left">
                <thead className="bg-[#191919] text-gray-400">
                  <tr>
                    {["종목", "기준 일봉", "RSI", "저항선 거리", "저항선 상태", "상승 다이버전스", "하락 다이버전스"].map((label) =>
                      <th key={label} scope="col" className="px-3 py-2">{label}</th>)}
                  </tr>
                </thead>
                <tbody className="tabular-nums">
                  {result.matches.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE).map((match) => (
                    <tr key={match.symbol} className={`border-t border-[#2a2a2a] ${match.priority === 1 ? "bg-emerald-950/40" : ""}`}>
                      <th scope="row" className="px-3 py-2 font-medium text-white">
                        {markets.has(match.symbol)
                          ? <button type="button" value={match.symbol} onClick={handleOpenChart} className="hover:text-emerald-300 hover:underline">{match.name ?? match.symbol}</button>
                          : match.name ?? match.symbol}
                        {match.name && <span className="ml-1.5 text-gray-400">{match.symbol}</span>}
                      </th>
                      <td className="px-3 py-2">{DATE_FORMAT.format(match.barTime)}</td>
                      <td className="px-3 py-2">{DECIMAL.format(match.rsi)}</td>
                      <td className="px-3 py-2">{match.distance === null ? "—" : DECIMAL.format(match.distance)}</td>
                      <td className="px-3 py-2">{rsiStateLabel(match.state, match.touches)}</td>
                      <td className="px-3 py-2">{match.divergence === "confirmed" ? "확정" : match.divergence === "candidate" ? "후보" : "—"}</td>
                      <td className="px-3 py-2">{match.bearishDivergence === "confirmed" ? "확정" : match.bearishDivergence === "candidate" ? "후보" : "—"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          {pageCount > 1 && (
            <div className="flex items-center justify-end gap-2">
              <button type="button" className={BUTTON} disabled={page === 0} onClick={handlePrevious}>이전 결과</button>
              <span>{page + 1} / {pageCount}</span>
              <button type="button" className={BUTTON} disabled={page + 1 >= pageCount} onClick={handleNext}>다음 결과</button>
            </div>
          )}
        </div>
      )}
    </details>
  );
}
