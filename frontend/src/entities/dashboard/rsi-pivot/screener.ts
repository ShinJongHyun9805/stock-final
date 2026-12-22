import type { DailyCandle } from "../model";
import { analyzeRsiPivots, toAnalysisBars } from "./analyze";
import { DASHBOARD_RSI_SETTINGS, type RsiPivotAnalysis, type TrendState } from "./model";

export interface ScanMarket {
  symbol: string;
  name?: string;
  candles: readonly DailyCandle[];
}

export interface ScanMatch {
  symbol: string;
  name?: string;
  barTime: number;
  rsi: number;
  distance: number | null;
  divergence: "confirmed" | "candidate" | null;
  bearishDivergence: "confirmed" | "candidate" | null;
  state: TrendState;
  touches: number;
  priority: number;
  score: number;
}

export interface ScanResult {
  count: number;
  insufficient: number;
  matches: ScanMatch[];
}

export type ScanMessage = { result: ScanResult } | { error: string };

const TOUCH_STATES: ReadonlySet<TrendState> = new Set([
  "REPEAT_CONTACT", "REPEAT_CONFIRMED", "REPEAT_REJECTED",
  "THIRD_TOUCH_CONTACT", "THIRD_TOUCH_CONFIRMED", "THIRD_TOUCH_REJECTED",
]);
const BREAKOUT_STATES: ReadonlySet<TrendState> = new Set(["BREAKOUT_CANDIDATE", "BREAKOUT_CONFIRMED"]);

function rank({ state, divergence, bearishDivergence, signalLine, barTime }: RsiPivotAnalysis): number {
  const approaching = state === "APPROACHING_THIRD_TOUCH" || state === "APPROACHING_REPEAT";
  if (divergence.bullish && approaching) return 1;
  if (divergence.bullish && TOUCH_STATES.has(state)) return 2;
  if (divergence.bullish) return 3;
  if (approaching || TOUCH_STATES.has(state) ||
      (BREAKOUT_STATES.has(state) && (!signalLine?.endedAt || signalLine.endedAt.time === barTime))) return 4;
  if (divergence.candidate) return 5;
  if (bearishDivergence.confirmed) return 6;
  if (bearishDivergence.candidate) return 7;
  return 0;
}

export function scanRsiMarkets(markets: readonly ScanMarket[]): ScanResult {
  const matches: ScanMatch[] = [];
  let insufficient = 0;

  for (const { symbol, name, candles } of markets) {
    const analysis = analyzeRsiPivots({ symbol, bars: toAnalysisBars(candles) }, DASHBOARD_RSI_SETTINGS);
    if (analysis.currentRsi === null || analysis.barTime === null) {
      insufficient++;
      continue;
    }
    const priority = rank(analysis);
    if (priority === 0) continue;
    matches.push({
      symbol, name, barTime: analysis.barTime, rsi: analysis.currentRsi, distance: analysis.distance,
      divergence: analysis.divergence.bullish ? "confirmed" : analysis.divergence.candidate ? "candidate" : null,
      bearishDivergence: analysis.bearishDivergence.confirmed ? "confirmed" : analysis.bearishDivergence.candidate ? "candidate" : null,
      state: analysis.state, touches: analysis.signalLine?.touches.length ?? 0, priority, score: analysis.signalLine?.score ?? 0,
    });
  }

  matches.sort((a, b) => a.priority - b.priority || b.score - a.score || a.symbol.localeCompare(b.symbol));
  return { count: markets.length, insufficient, matches };
}
