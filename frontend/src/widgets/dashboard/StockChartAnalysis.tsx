"use client";

import { useSearchParams } from "next/navigation";
import { useCallback, useEffect, useRef, useState, type ComponentType, type ChangeEvent, type FormEvent } from "react";
import { BarChart3, ChevronLeft, ChevronRight, Search, Trash2 } from "lucide-react";
import { useAuth } from "@/src/entities/auth/AuthContext";
import { getDailyCandles, getStockName, searchStockTickers } from "@/src/entities/dashboard/api";
import type { DailyCandle, StockTickerMatch } from "@/src/entities/dashboard/model";
import { selectChart, SYMBOL_PATTERN, type ChartPages } from "@/src/entities/dashboard/chart-pages";
import { RsiPivotScanner } from "./RsiPivotScanner";
import { StockChartWorkspace } from "./StockChartWorkspace";

interface Market {
  candles: DailyCandle[];
  revision: number;
}

interface CandleRequest {
  controller: AbortController;
  result: Promise<void>;
}

const PAGE_BUTTON = "grid size-8 place-items-center rounded-md border border-[#353535] bg-[#181818] text-gray-200 hover:border-emerald-600 disabled:opacity-40";
interface ChartLookupProps {
  lessonChart?: ComponentType<{ symbol: string; candles: DailyCandle[] }>;
}

export function StockChartAnalysis({ lessonChart }: ChartLookupProps = {}) {
  const { user } = useAuth();
  const ticker = useSearchParams().get("ticker")?.trim().toUpperCase() ?? "";
  const initialTicker = SYMBOL_PATTERN.test(ticker) ? ticker : "";
  return user ? <StockChartAnalysisPanel lessonChart={lessonChart} key={`${user.id}:${initialTicker}`} userId={user.id} initialTicker={initialTicker} /> : null;
}

function StockChartAnalysisPanel({ userId, initialTicker, lessonChart: LessonChart }: ChartLookupProps & { userId: number; initialTicker: string }) {
  const storageKey = `stock:${LessonChart ? "lesson5" : "dashboard"}:chart-symbols:v1:${userId}`;
  const [symbol, setSymbol] = useState("");
  const [pages, setPages] = useState(() => {
    const saved = readChartPages(storageKey);
    return initialTicker ? selectChart(saved, initialTicker) : saved;
  });
  const [markets, setMarkets] = useState(() => new Map<string, Market>());
  const [isLoading, setIsLoading] = useState(false);
  const [choices, setChoices] = useState<{ query: string; matches: StockTickerMatch[] } | null>(null);
  const [error, setError] = useState("");
  const [pageFailure, setPageFailure] = useState<{ symbol: string; message: string } | null>(null);
  const pending = useRef(new Map<string, CandleRequest>());
  const search = useRef<{ id: number; ticker: string; resolution: AbortController | null }>({ id: 0, ticker: "", resolution: null });
  const activeSymbol = pages.symbols[pages.index];
  const activeName = activeSymbol ? pages.names[activeSymbol] : undefined;
  const activeLabel = activeName ? `${activeName} (${activeSymbol})` : activeSymbol;
  const market = activeSymbol ? markets.get(activeSymbol) : undefined;
  const pageError = pageFailure?.symbol === activeSymbol ? pageFailure?.message : undefined;

  useEffect(() => {
    const requests = pending.current;
    const currentSearch = search.current;
    return () => {
      currentSearch.id++;
      currentSearch.resolution?.abort();
      for (const { controller } of requests.values()) controller.abort();
      requests.clear();
    };
  }, []);

  useEffect(() => {
    try {
      window.sessionStorage.setItem(storageKey, JSON.stringify({ symbols: pages.symbols, names: pages.names }));
    } catch {
      // The current page remains usable when browser storage is unavailable.
    }
  }, [pages.symbols, pages.names, storageKey]);

  const loadMarket = useCallback((ticker: string) => {
    const existing = pending.current.get(ticker);
    if (existing) return existing.result;

    const controller = new AbortController();
    const { signal } = controller;
    // Let effect cleanup cancel a queued request before it reaches the API.
    const result = Promise.resolve().then(async () => {
      signal.throwIfAborted();
      const candles = await getDailyCandles(ticker, signal);
      signal.throwIfAborted();
      if (!candles.length) throw new Error(`${ticker}의 과거 일봉이 없습니다.`);

      setMarkets((current) => new Map(current).set(ticker, {
        candles,
        revision: (current.get(ticker)?.revision ?? 0) + 1,
      }));
    }).finally(() => {
      if (pending.current.get(ticker)?.controller === controller) pending.current.delete(ticker);
    });
    pending.current.set(ticker, { controller, result });
    return result;
  }, []);

  useEffect(() => {
    if (!activeSymbol || market || pageError) return;

    let ignore = false;
    void loadMarket(activeSymbol).catch((cause) => {
      if (!ignore) setPageFailure({ symbol: activeSymbol, message: lookupErrorMessage(cause) });
    });
    return () => { ignore = true; };
  }, [activeSymbol, loadMarket, market, pageError]);

  useEffect(() => {
    if (!activeSymbol || !market || activeName) return;

    const controller = new AbortController();
    void getStockName(activeSymbol, controller.signal).then(({ name }) => {
      if (!name?.trim() || controller.signal.aborted) return;

      setPages((current) => current.symbols.includes(activeSymbol)
        ? { ...current, names: { ...current.names, [activeSymbol]: name.trim() } }
        : current);
    }).catch(() => {
      // The ticker remains visible if name lookup is unavailable.
    });
    return () => controller.abort();
  }, [activeSymbol, activeName, market]);

  const changeSymbol = useCallback((event: ChangeEvent<HTMLInputElement>) => {
    setSymbol(event.target.value);
    setChoices(null);
  }, []);
  const previousPage = useCallback(() => {
    setPageFailure(null);
    setPages((current) => ({ ...current, index: Math.max(0, current.index - 1) }));
  }, []);
  const nextPage = useCallback(() => {
    setPageFailure(null);
    setPages((current) => ({ ...current, index: Math.min(current.symbols.length - 1, current.index + 1) }));
  }, []);
  const openChart = useCallback((ticker: string) => {
    setPageFailure(null);
    setPages((current) => {
      const index = current.symbols.indexOf(ticker);
      return index === -1 ? current : { ...current, index };
    });
  }, []);
  const activeTab = useRef<HTMLButtonElement>(null);
  useEffect(() => {
    const tab = activeTab.current;
    const strip = tab?.parentElement;
    if (!tab || !strip) return;
    const reveal = () => {
      const left = tab.offsetLeft;
      const right = left + tab.offsetWidth;
      if (left < strip.scrollLeft) strip.scrollLeft = left;
      else if (right > strip.scrollLeft + strip.clientWidth) strip.scrollLeft = right - strip.clientWidth;
    };
    reveal();
    const observer = new ResizeObserver(reveal);
    observer.observe(strip);
    return () => observer.disconnect();
  }, [activeSymbol, pages.names]);
  const retryPage = useCallback(() => setPageFailure(null), []);

  const removeChart = useCallback(() => {
    if (!activeSymbol) return;

    const currentSearch = search.current;
    if (currentSearch.ticker === activeSymbol || currentSearch.resolution) {
      currentSearch.id++;
      currentSearch.resolution?.abort();
      currentSearch.resolution = null;
      currentSearch.ticker = "";
      setIsLoading(false);
    }
    const request = pending.current.get(activeSymbol);
    pending.current.delete(activeSymbol);
    request?.controller.abort();

    setMarkets((current) => {
      const remaining = new Map(current);
      remaining.delete(activeSymbol);
      return remaining;
    });
    setPageFailure((failure) => failure?.symbol === activeSymbol ? null : failure);
    setPages((current) => {
      const removedIndex = current.symbols.indexOf(activeSymbol);
      if (removedIndex === -1) return current;

      const symbols = current.symbols.filter((ticker) => ticker !== activeSymbol);
      const names = { ...current.names };
      delete names[activeSymbol];
      const index = current.index - Number(removedIndex < current.index);
      return { symbols, names, index: Math.max(0, Math.min(index, symbols.length - 1)) };
    });
  }, [activeSymbol]);

  const lookupChart = useCallback(async (selection?: StockTickerMatch) => {
    const query = symbol.trim();
    if (!query) return;
    const currentSearch = search.current;
    const id = ++currentSearch.id;
    currentSearch.resolution?.abort();
    currentSearch.ticker = "";
    currentSearch.resolution = null;
    setIsLoading(true);
    setError("");
    setChoices(null);
    try {
      const fallbackTicker = query.toUpperCase();
      const canUseTicker = SYMBOL_PATTERN.test(fallbackTicker);
      if (!selection) {
        const controller = new AbortController();
        currentSearch.resolution = controller;
        const matches = await searchStockTickers(query, controller.signal).catch((cause) => {
          if (canUseTicker && !controller.signal.aborted) return [];
          throw cause;
        });
        if (id !== currentSearch.id) return;
        currentSearch.resolution = null;
        if (matches.length > 1) {
          setChoices({ query, matches });
          return;
        }
        selection = matches[0];
      }

      if (!selection && !canUseTicker) throw new Error("일치하는 종목이 없습니다.");
      const ticker = selection?.symbol ?? fallbackTicker;
      const name = selection?.name;
      currentSearch.ticker = ticker;
      await loadMarket(ticker);
      if (id !== currentSearch.id) return;

      setPageFailure(null);
      setPages(current => selectChart(current, ticker, name));
      setSymbol((current) => current === symbol ? "" : current);
    } catch (cause) {
      if (id === currentSearch.id) setError(lookupErrorMessage(cause));
    } finally {
      if (id === currentSearch.id) {
        currentSearch.resolution = null;
        currentSearch.ticker = "";
        setIsLoading(false);
      }
    }
  }, [loadMarket, symbol]);

  const lookup = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void lookupChart();
  };

  return (
    <section aria-labelledby="stock-analysis-title" className="min-w-0 rounded-lg border border-[#2a2a2a] bg-[#141414]">
      <header className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3 border-b border-[#2a2a2a] px-4 py-4 sm:px-5">
        <div className="flex items-center gap-3">
          <span className="grid size-9 place-items-center rounded-md border border-emerald-900/70 bg-emerald-950/40 text-emerald-400">
            <BarChart3 size={17} aria-hidden="true" />
          </span>
          <div>
            <h2 id="stock-analysis-title" className="text-sm font-semibold text-white">종목 차트 분석</h2>
            <p className="mt-1 text-xs text-gray-400">토스증권 일봉{!LessonChart && " · 분봉"}</p>
          </div>
        </div>
        <form className="flex w-full gap-2 sm:w-auto" onSubmit={lookup}>
          <label className="sr-only" htmlFor="chart-symbol">종목명, 종목 코드 또는 티커</label>
          <div className="relative min-w-0 flex-1">
            <Search size={14} aria-hidden="true" className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-gray-500" />
            <input id="chart-symbol" className="h-9 w-full rounded-md border border-[#353535] bg-[#101010] pl-9 pr-2 text-sm text-white placeholder:text-gray-500 sm:w-48"
              placeholder="예: 삼성전자" value={symbol} onChange={changeSymbol} maxLength={255}
              autoComplete="off" spellCheck={false} required />
          </div>
          <button type="submit" disabled={isLoading} className="shrink-0 rounded-md bg-emerald-700 px-3 text-xs font-semibold text-white hover:bg-emerald-600 disabled:opacity-50">
            {isLoading ? "조회 중…" : activeSymbol ? "새 차트 조회" : "차트 조회"}
          </button>
        </form>
      </header>
      {!LessonChart && <RsiPivotScanner markets={markets} names={pages.names} onOpenChart={openChart} />}

      {choices?.query === symbol.trim() && (
        <div className="space-y-2 border-b border-[#2a2a2a] px-4 py-3 sm:px-5">
          <p role="status" className="text-xs text-gray-300">조회할 종목을 선택해 주세요.</p>
          <ul aria-label="종목 검색 결과" className="grid max-h-48 grid-cols-1 gap-2 overflow-y-auto sm:grid-cols-2">
            {choices.matches.map((match) => (
              <li key={match.symbol} className="min-w-0">
                <button type="button" onClick={() => void lookupChart(match)}
                  className="flex w-full flex-wrap items-baseline gap-x-2 rounded-md border border-[#353535] px-3 py-2 text-left text-xs text-gray-200 hover:border-emerald-600">
                  <span className="break-all font-medium">{match.name}</span>
                  <span className="text-gray-400">{match.symbol} · {match.market}</span>
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}
      {error && <p role="alert" className="px-4 pt-4 text-sm text-red-300 sm:px-5">{error}</p>}
      {activeSymbol ? (
        <>
          <nav aria-label="종목 차트 페이지" className="flex items-center gap-2 px-4 pt-3 sm:px-5">
            <button type="button" aria-label="이전 차트" onClick={previousPage} disabled={pages.index === 0} className={PAGE_BUTTON}>
              <ChevronLeft size={16} aria-hidden="true" />
            </button>
            <div role="group" aria-label="조회한 종목 차트" className="relative flex min-w-0 flex-1 gap-1 overflow-x-auto [scrollbar-width:thin]">
              {pages.symbols.map((ticker, index) => {
                const selected = ticker === activeSymbol;
                const name = pages.names[ticker];
                const label = name ? `${name} (${ticker})` : ticker;
                return (
                  <button key={ticker} type="button" ref={selected ? activeTab : null}
                    title={label} aria-current={selected ? "page" : undefined}
                    onClick={() => openChart(ticker)}
                    className={`flex h-8 max-w-full shrink-0 cursor-pointer items-center whitespace-nowrap rounded-md border px-2.5 text-xs tabular-nums focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-white ${
                      selected
                        ? "border-emerald-500 bg-emerald-950 text-emerald-300"
                        : "border-[#353535] bg-[#181818] text-gray-300 hover:border-emerald-600 hover:text-white"
                    }`}>
                    <span className="mr-1 shrink-0">{index + 1} / {pages.symbols.length} ·</span>
                    {name && <span className="mr-1 truncate">{name}</span>}
                    <span className="shrink-0">{name ? `(${ticker})` : ticker}</span>
                  </button>
                );
              })}
            </div>
            <span aria-live="polite" aria-atomic="true" className="sr-only">
              {activeLabel} 차트 {pages.index + 1} / {pages.symbols.length} 페이지
            </span>
            <button type="button" aria-label="다음 차트" onClick={nextPage} disabled={pages.index === pages.symbols.length - 1} className={PAGE_BUTTON}>
              <ChevronRight size={16} aria-hidden="true" />
            </button>
            <button type="button" onClick={removeChart} title={`${activeLabel} 차트 목록에서 삭제`}
              aria-label={`${activeLabel} 차트 삭제`}
              className="inline-flex h-8 shrink-0 items-center gap-1.5 rounded-md border border-[#353535] bg-[#181818] px-2.5 text-xs text-red-300 hover:border-red-500">
              <Trash2 size={14} aria-hidden="true" />
              <span className="hidden sm:inline">차트 삭제</span>
            </button>
          </nav>
          {market && LessonChart ? (
            <LessonChart symbol={activeSymbol} key={`${activeSymbol}:${market.revision}`} candles={market.candles} />
          ) : market ? (
            <StockChartWorkspace key={`${activeSymbol}:${market.revision}`} symbol={activeSymbol} name={activeName}
              candles={market.candles} />
          ) : pageError ? (
            <div className="flex flex-wrap items-center gap-3 px-4 py-5 sm:px-5">
              <p role="alert" className="text-sm text-red-300">{pageError}</p>
              <button type="button" onClick={retryPage} className="rounded-md border border-[#353535] px-3 py-1.5 text-xs text-gray-200 hover:border-emerald-600">
                다시 조회
              </button>
            </div>
          ) : (
            <p role="status" className="grid min-h-28 place-items-center px-4 text-center text-sm text-gray-400">
              {activeLabel}의 일봉을 불러오는 중입니다.
            </p>
          )}
        </>
      ) : (
        <p role="status" className="grid min-h-28 place-items-center px-4 text-center text-sm text-gray-400">
          {isLoading ? "종목의 일봉을 불러오는 중입니다." : LessonChart ? "종목을 조회하면 이평선 쌍봉과 다음 5이평 조건이 표시됩니다." : "종목을 조회하면 일봉 차트와 보조지표가 표시됩니다."}
        </p>
      )}
    </section>
  );
}

function readChartPages(storageKey: string): ChartPages {
  const empty: ChartPages = { symbols: [], names: {}, index: 0 };
  if (typeof window === "undefined") return empty;

  try {
    const saved = window.sessionStorage.getItem(storageKey);
    if (saved === null) return empty;

    const data = JSON.parse(saved) as { symbols?: unknown; names?: unknown } | unknown[] | null;
    const savedSymbols = Array.isArray(data) ? data : data?.symbols;
    if (!Array.isArray(savedSymbols)) return empty;

    const symbols = [...new Set(savedSymbols.filter((ticker): ticker is string => typeof ticker === "string" && SYMBOL_PATTERN.test(ticker)))];
    const savedNames = Array.isArray(data) ? null : data?.names;
    const names: Record<string, string> = {};
    if (savedNames && typeof savedNames === "object") {
      for (const ticker of symbols) {
        const name = (savedNames as Record<string, unknown>)[ticker];
        if (typeof name === "string" && name.trim()) names[ticker] = name.trim();
      }
    }
    return { symbols, names, index: 0 };
  } catch {
    return empty;
  }
}

function lookupErrorMessage(cause: unknown): string {
  return cause instanceof Error && cause.message ? cause.message : "일봉 조회에 실패했습니다.";
}
