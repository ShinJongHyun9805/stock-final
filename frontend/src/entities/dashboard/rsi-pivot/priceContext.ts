import { shortStochasticK } from "./followUp";
import type { AnalysisBar, Pivot, PriceContext } from "./model";

// Only use a swing high that was already known before the comparison bar.
export function priceContext(
  bars: readonly AnalysisBar[], highs: readonly Pivot[], index: number, lastFinalized: number, lookback: number,
): PriceContext | null {
  if (index < 0 || !Number.isFinite(bars[index].close)) return null;
  const { time, close } = bars[index];
  const start = Math.max(0, index - lookback + 1);
  let previousHigh: Pivot | null = null;
  for (let i = highs.length - 1; i >= 0 && highs[i].index >= start; i--) {
    if ((highs[i].confirmedAt?.index ?? Infinity) <= Math.min(index - 1, lastFinalized)) {
      previousHigh = highs[i];
      break;
    }
  }
  const priceState = !previousHigh ? null : close <= previousHigh.value ? "below" :
    bars[index - 1].close <= previousHigh.value ? "crossed" : "above";

  // Measure the path without assuming a maximum duration for a fast move.
  let traversal: PriceContext["traversal"] = null;
  let origin: { index: number; low: boolean } | null = null;
  let reversals = 0;
  let k: number | null = null;
  for (let i = start; i <= index; i++) {
    const previous = k;
    k = shortStochasticK(bars, i);
    if (k === null || !Number.isFinite(k)) {
      origin = traversal = k = null;
      continue;
    }
    if (origin && previous !== null && (origin.low ? k < previous : k > previous)) reversals++;
    if (k > 20 && k < 80) continue;
    const low = k <= 20;
    if (origin && origin.low !== low) {
      traversal = {
        direction: low ? "down" : "up", start: bars[origin.index].time, end: bars[i].time,
        bars: i - origin.index, reversals,
      };
    }
    origin = { index: i, low };
    reversals = 0;
  }
  return { time, close, finalized: index <= lastFinalized, previousHigh, priceState, k, traversal };
}
