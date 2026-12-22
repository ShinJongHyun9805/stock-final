import { priceContext } from "./priceContext";
import type { ChartTimeframe } from "../timeframe";
import type { DailyCandle } from "../model";
import { findDivergence } from "./divergence";
import { bearishPatterns } from "./bearishPatterns";
import { breakoutStochastic, followBreakdown, followBreakout, followSupport } from "./followUp";
import { RSI_PIVOT_SETTINGS, type AnalysisBar, type DivergenceSignal, type Pivot, type PivotSet, type RsiPivotAnalysis, type RsiPivotSettings, type Sample } from "./model";
import { detectPivots } from "./pivotDetector";
import { evaluateTrendlines, trendValue } from "./trendlines";

interface AnalysisInput {
  timeframe?: ChartTimeframe;
  symbol: string;
  bars: readonly AnalysisBar[];
  rsi?: readonly Sample[];
  completedThrough?: number;
  asOf?: number;
}

export function analyzeRsiPivots(
  { symbol, timeframe = "1D", bars, rsi, completedThrough = bars.at(-1)?.time ?? -Infinity, asOf }: AnalysisInput,
  settings: RsiPivotSettings = RSI_PIVOT_SETTINGS,
): RsiPivotAnalysis {
  const last = bars.length - 1;
  const barTime = bars[last]?.time ?? null;
  let lastFinalized = last;
  while (lastFinalized >= 0 && bars[lastFinalized].time > completedThrough) lastFinalized--;
  const start = Math.max(0, bars.length - settings.lookback);
  const times = bars.map(({ time }) => time);
  const values = rsi
    ? bars.map((_, index) => Number.isFinite(rsi[index]) ? rsi[index] : null)
    : calculateWilderRsi(bars, settings.rsiPeriod);
  const rsiHighs = detectPivots(times, values, "high", lastFinalized, settings);
  const rsiLows = detectPivots(times, values, "low", lastFinalized, settings);
  const priceHighs = detectPivots(times, bars.map(({ high }) => high), "high", lastFinalized, settings);
  const priceLows = detectPivots(times, bars.map(({ low }) => low), "low", lastFinalized, settings);
  const resistance = evaluateTrendlines(bars, values, rsiHighs.confirmed.filter(({ index }) => index >= start), lastFinalized, settings, 1);
  const support = evaluateTrendlines(bars, values, rsiLows.confirmed.filter(({ index }) => index >= start), lastFinalized, settings, -1);
  const lows = findDivergence("low", bars, values, priceLows, rsiLows, start, lastFinalized, settings);

  const highs = findDivergence("high", bars, values, priceHighs, rsiHighs, start, lastFinalized, settings);
  const breakdown = followBreakdown(bars, values, support.archived, highs.confirmedBars, lastFinalized, settings.touchTolerance);
  const currentRsi = values[last] ?? null;
  const latestArchived = resistance.archived[0];
  const currentEvent = latestArchived?.endedAt?.index === last ? latestArchived : null;
  const selected = resistance.active;
  const display = currentEvent?.state === "BREAKOUT_CONFIRMED" && (!selected || currentEvent === resistance.previous || currentEvent.score > selected.score)
    ? currentEvent
    : selected ?? currentEvent ?? resistance.provisionalInvalidation ?? latestArchived;
  const resistanceValue = display && display.state !== "INVALIDATED" &&
    (!display.endedAt || display.endedAt.index === last) ? trendValue(display, last) : null;
  const confirmedBreakout = resistance.archived.find(({ state }) => state === "BREAKOUT_CONFIRMED");
  const stochasticLine = display?.state === "BREAKOUT_CANDIDATE" ? display : confirmedBreakout;
  const patterns = bearishPatterns(highs.history, rsiHighs.confirmed, rsiLows.confirmed, bars, values, lastFinalized, settings);
  return {
    priceContext: settings.repeatTouches ? priceContext(bars, priceHighs.confirmed, last, lastFinalized, settings.lookback) : null,
    breakoutContext: settings.repeatTouches && stochasticLine?.breakoutAt
      ? priceContext(bars, priceHighs.confirmed, stochasticLine.breakoutAt.index, lastFinalized, settings.lookback) : null,
    symbol, timeframe, asOf: asOf ?? barTime, barTime, barFinalized: last >= 0 && last === lastFinalized,
    rsiPeriod: settings.rsiPeriod, currentRsi, resistanceValue,
    distance: currentRsi === null || resistanceValue === null ? null : resistanceValue - currentRsi,
    resistanceHistory: resistance.history, supportHistory: support.history,
    resistance: selected, support: support.active, archivedResistance: resistance.archived, signalLine: display ?? null,
    supportFollowUp: followSupport(
      bars, values, support.active ?? support.provisionalInvalidation, support.archived, lastFinalized, settings),
    breakoutFollowUp: followBreakout(bars, values, confirmedBreakout, lastFinalized, settings.touchTolerance),
    breakoutStochastic: breakoutStochastic(bars, stochasticLine?.breakoutAt, lastFinalized),
    state: display?.state ?? "NO_VALID_TRENDLINE",
    reasons: display?.reasons ?? [currentRsi === null ? "RSI 계산에 필요한 봉이 부족합니다." : "유효한 RSI 하락 저항선이 없습니다."],
    higherLow: detectHigherLow(rsiLows, start, values),
    rsiPivots: combinePivots(rsiHighs, rsiLows, start),
    pricePivots: combinePivots(priceHighs, priceLows, start),
    divergenceHistory: [...lows.history, ...highs.history].sort((a, b) => a.confirmedAt.index - b.confirmedAt.index),
    bearishPatterns: patterns,
    blueSupportRecovery: patterns.find(p => p.recovery?.event.index === lastFinalized)?.recovery,
    divergence: { invalidatedAt: lows.invalidatedAt, bullish: !!lows.confirmed, confirmed: bullishSignal(lows.confirmed), candidate: bullishSignal(lows.candidate) },
    bearishDivergence: {
      confirmed: highs.confirmed, candidate: highs.candidate,
      invalidatedAt: highs.invalidatedAt, supportBreakAt: breakdown.supportBreakAt,
    },
    breakdownFollowUp: breakdown.followUp,
  };
}

// Only adjacent RSI lows matter here. Price pairing and minimum divergence
// magnitude belong to findDivergence and must not suppress a higher low.
function detectHigherLow(lows: PivotSet, start: number, values: readonly Sample[]) {
  const rising = (first?: Pivot, second?: Pivot) => {
    if (!first || !second || first.index < start || second.value <= first.value) return null;
    for (let i = first.index + 1; i < second.index; i++) {
      if (values[i] == null) return null;
    }
    return { first, second };
  };
  const latest = lows.confirmed.at(-1);
  return {
    candidate: rising(latest, lows.candidates.at(-1)),
    confirmed: rising(lows.confirmed.at(-2), latest),
  };
}

function bullishSignal(signal: DivergenceSignal | null) {
  if (!signal) return null;
  const { first, second } = signal;
  return { ...signal, rsiRise: second.rsi.value - first.rsi.value, priceDrop: (first.price.value - second.price.value) / first.price.value };
}

function combinePivots(first: PivotSet, second: PivotSet, start: number): PivotSet {
  return {
    confirmed: [...first.confirmed, ...second.confirmed].filter(({ index }) => index >= start).sort((a, b) => a.index - b.index),
    candidates: [...first.candidates, ...second.candidates].filter(({ index }) => index >= start).sort((a, b) => a.index - b.index),
  };
}

export function candleTime(tradeDate: string): number {
  return Date.parse(tradeDate);
}

export function toAnalysisBars(candles: readonly DailyCandle[]): AnalysisBar[] {
  return candles.map(({ tradeDate, high, low, close }) => ({ time: candleTime(tradeDate), high, low, close }));
}

export function calculateWilderRsi(bars: readonly Pick<AnalysisBar, "close">[], period: number): Sample[] {
  let previous = NaN;
  let gain = 0;
  let loss = 0;
  let count = 0;
  const alpha = 1 / period;
  return bars.map(({ close }) => {
    const delta = close - previous;
    previous = close;
    if (!Number.isFinite(delta)) {
      count = 0;
      gain = 0;
      loss = 0;
      return null;
    }
    const up = Math.max(delta, 0);
    const down = Math.max(-delta, 0);
    if (count < period) {
      gain += up;
      loss += down;
      if (++count < period) return null;
      gain /= period;
      loss /= period;
    } else {
      gain = alpha * up + (1 - alpha) * gain;
      loss = alpha * down + (1 - alpha) * loss;
    }
    return loss === 0 ? 100 : 100 - 100 / (1 + gain / loss);
  });
}
