import { apiFetch } from "@/src/shared/api/client";
import type { DailyCandle, MarketIndex, MinuteSnapshot, StockTickerMatch } from "@/src/entities/dashboard/model";

export function getDashboardMarketIndices(): Promise<MarketIndex[]> {
  return apiFetch<MarketIndex[]>("/api/v1/dashboard/market-indices");
}

export function getDailyCandles(symbol: string, signal: AbortSignal): Promise<DailyCandle[]> {
  const query = new URLSearchParams({ symbol });
  return apiFetch<DailyCandle[]>(`/api/v1/dashboard/daily-candles?${query}`, { signal });
}

export function getMinuteCandles(symbol: string, minutes: string, signal: AbortSignal): Promise<MinuteSnapshot> {
  const query = new URLSearchParams({ symbol, minutes });
  return apiFetch<MinuteSnapshot>(`/api/v1/dashboard/minute-candles?${query}`, { signal });
}

export function getStockName(symbol: string, signal: AbortSignal): Promise<{ name: string | null }> {
  const query = new URLSearchParams({ symbol });
  return apiFetch<{ name: string | null }>(`/api/v1/dashboard/stock-name?${query}`, { signal });
}

export function searchStockTickers(query: string, signal: AbortSignal): Promise<StockTickerMatch[]> {
  const parameters = new URLSearchParams({ query });
  return apiFetch<StockTickerMatch[]>(`/api/v1/dashboard/stock-search?${parameters}`, { signal });
}
