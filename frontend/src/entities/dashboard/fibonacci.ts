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

function priceSwings(bars: readonly AnalysisBar[], completedThrough: number) {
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

  return { highs: highs.confirmed, lows: lows.confirmed, qualifies, lastClosed };
}

export function selectFibonacciPivots(bars: readonly AnalysisBar[], completedThrough: number) {
  const { highs, lows, qualifies, lastClosed } = priceSwings(bars, completedThrough);
  const bottom = lows.at(-1);
  if (!bottom) return { peak: undefined, bottom, rebound: undefined };

  const previousHighs = highs.filter(high => high.index < bottom.index && qualifies(high, bottom));
  let peak = previousHighs.at(-1);
  let rebound: Pivot | undefined;
  for (const high of highs) {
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
      kind: "high", index, time: bars[index].time, value: highest,
      confirmedAt: right <= lastClosed ? { index: right, time: bars[right].time } : null,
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

const OUTER_LEVELS = [
  { ratio: 1.272, color: "#b8a1f8" },
  { ratio: 1.382, color: "#a092ec" },
  { ratio: 1.414, color: "#9284d9" },
  { ratio: 2.618, color: "#6687f3" },
];
const ALL_LEVELS = [...FIBONACCI_LEVELS, ...OUTER_LEVELS].sort((a, b) => a.ratio - b.ratio);

function project(origin: number, from: number, to: number, ratio: number, log: boolean) {
  return log ? origin * (to / from) ** ratio : origin + (to - from) * ratio;
}

export function fibonacciLevels(start: number, end: number, log = false, outer = false) {
  return (outer ? ALL_LEVELS : FIBONACCI_LEVELS).map(level => ({
    ...level, price: level.ratio === 1 ? start : project(end, end, start, level.ratio, log),
  })).filter(level => Number.isFinite(level.price) && level.price > 0);
}

export function extensionLevels(a: number, b: number, c: number, log = false) {
  return [0, 0.25, 0.5, 0.75, 1, 1.5, 1.618, 2.618].map(ratio => ({
    ratio, price: project(c, a, b, ratio, log),
  })).filter(level => Number.isFinite(level.price) && level.price > 0);
}

// Use the last completed swing into the first boundary pivot as the measuring wave.
// A new confirmed same-side pivot replaces the boundary prospectively only.
export function selectFibonacciExtension(bars: readonly AnalysisBar[], completedThrough: number, log = false) {
  const { highs, lows, qualifies, lastClosed } = priceSwings(bars, completedThrough);
  function latest(boundary: Pivot[], opposite: Pivot[], direction: 1 | -1) {
    for (let j = boundary.length - 1; j >= 1; j--) {
      const b = boundary[j - 1];
      const second = boundary[j];
      if (direction * (second.value - b.value) >= 0) continue;
      const a = opposite.findLast(p => p.index < b.index);
      if (!a || !qualifies(a, b) || Math.min(a.value, b.value, second.value) <= 0) continue;
      const through = Math.min(lastClosed, (boundary[j + 1]?.confirmedAt?.index ?? Infinity) - 1);
      const line = (i: number) => project(b.value, b.value, second.value,
        (i - b.index) / (second.index - b.index), log);
      // Reject lines already crossed before both pivots could be known.
      for (let i = b.index + 1; i <= through; i++) {
        const value = line(i);
        if (!(value > 0) || !Number.isFinite(value)) break;
        if (direction * (bars[i].close - value) <= 0) continue;
        if (i < second.index + FIBONACCI_SPAN || direction * (bars[i].close - bars[i - 1].close) <= 0) break;
        const c = { index: i, time: bars[i].time, value };
        const levels = extensionLevels(a.value, b.value, value, log);
        const reached = levels.findLast(level => direction * (bars[lastClosed].close - level.price) >= 0);
        const next = levels.find(level => direction * (bars[lastClosed].close - level.price) < 0);
        return { a, b, second, c, direction, levels, reached, next };
      }
    }
  }
  const up = latest(highs, lows, 1);
  const down = latest(lows, highs, -1);
  return up && (!down || up.c.index > down.c.index) ? up : down;
}
