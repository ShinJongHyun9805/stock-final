export interface MarketIndex {
  code: string;
  name: string;
  provider: string;
  providerSymbol: string;
  tradeDate: string | null;
  value: number | null;
  change: number | null;
  changeRate: number | null;
}

export interface DailyCandle {
  tradeDate: string;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
  currency: string;
}

export type LiveChartState = "CONNECTING" | "LIVE" | "RECONNECTING" | "PAUSED" | "DISABLED" | "REJECTED" | "UNAVAILABLE";

export interface LiveChartTrade {
  tradeDate: string;
  timestamp: number;
  open: number;
  price: number;
  high: number;
  low: number;
  currency: string;
}

export interface LiveChartSnapshot {
  candles: DailyCandle[];
  requestedAt: number;
}

export interface MinuteSnapshot {
  candles: (Omit<DailyCandle, "tradeDate"> & { timestamp: string; coveredUntil: string })[];
  requestedAt: number;
}

export interface StockTickerMatch {
  symbol: string;
  name: string;
  market: string;
}
