import type { AnalysisBar, Pivot } from "./rsi-pivot/model";
import { detectPivots } from "./rsi-pivot/pivotDetector";
import { wilderAverage } from "./wilderAverage";

export const FIBONACCI_SPAN = 3;
export const FIBONACCI_LEVELS = [
  { ratio: 0, color: "#a5a9b5" },
  { ratio: 0.236, color: "#ef737b" },
  { ratio: 0.382, color: "#efa64e" },
  { ratio: 0.5, color: "#75ba78" },
  { ratio: 0.618, color: "#50b9a6" },
  { ratio: 0.786, color: "#54bace" },
  { ratio: 1, color: "#a5a9b5" },
  { ratio: 1.618, color: "#6687f3" },
] as const;
const ATR_PERIOD = 14;
const MIN_WAVE_ATR = 2;
const DEEP_RETRACEMENT = 0.618;

export function selectFibonacciPivots(bars: readonly AnalysisBar[], completedThrough: number) {
  const times = bars.map(bar => bar.time);
  const lastClosed = times.findLastIndex(time => time <= completedThrough);
  const window = { left: FIBONACCI_SPAN, right: FIBONACCI_SPAN, minGap: 1 };
  const highs = detectPivots(times, bars.map(bar => bar.high), "high", lastClosed, window);
  const lows = detectPivots(times, bars.map(bar => bar.low), "low", lastClosed, window);
  const atr = wilderAverage(bars.map(({ high, low }, index) => {
    const previousClose = bars[index - 1]?.close;
    return previousClose === undefined ? high - low : Math.max(high - low, high - previousClose, previousClose - low);
  }), ATR_PERIOD);

  function qualifies(start: Pivot, end: Pivot) {
    const move = end.kind === "high" ? end.value - start.value : start.value - end.value;
    const volatility = atr[end.index];
    return volatility != null && move > 0 && move >= MIN_WAVE_ATR * volatility;
  }

  const bottom = lows.confirmed.at(-1);
  if (!bottom) return { peak: undefined, bottom, rebound: undefined };

  const previousHighs = highs.confirmed.filter(high => high.index < bottom.index && qualifies(high, bottom));
  let peak = previousHighs.at(-1);
  let rebound: Pivot | undefined;
  for (const high of highs.confirmed) {
    if (high.index > bottom.index && qualifies(bottom, high) && (!rebound || high.value > rebound.value)) {
      rebound = high;
    }
  }
  const afterBottom = bars.slice(bottom.index + 1);
  const highest = afterBottom.reduce((value, bar) => Math.max(value, bar.high), -Infinity);
  if (afterBottom.length && highest >= (rebound?.value ?? -Infinity)) {
    // The last bar at a shared high starts the three-bar confirmation clock.
    const index = bars.findLastIndex(bar => bar.high === highest);
    const right = index + FIBONACCI_SPAN;
    const candidate: Pivot = {
      kind: "high", index, time: times[index], value: highest,
      confirmedAt: right <= lastClosed ? { index: right, time: times[right] } : null,
    };
    const left = bars.slice(Math.max(0, index - FIBONACCI_SPAN), index);
    if (left.length === FIBONACCI_SPAN && left.every(bar => bar.high <= highest) &&
        (candidate.confirmedAt || afterBottom.every(bar => bar.low >= bottom.value)) && qualifies(bottom, candidate)) {
      rebound = candidate;
    }
  }

  if (peak && rebound && rebound.value > peak.value) {
    const rise = rebound.value - bottom.value;
    const highAboveC = previousHighs.findLast(high => high.value > rebound.value);
    peak = previousHighs.findLast(high => rise <= DEEP_RETRACEMENT * (high.value - bottom.value))
      ?? highAboveC
      ?? previousHighs.reduce((highest, high) => high.value >= highest.value ? high : highest);
  }
  return { peak, bottom, rebound };
}

export function fibonacciLevels(start: number, end: number) {
  return FIBONACCI_LEVELS.map(level => ({
    ...level, price: end + (start - end) * level.ratio,
  }));
}
