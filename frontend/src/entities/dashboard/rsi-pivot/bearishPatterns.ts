import { trackThirdLow } from "./followUp";
import type { AnalysisBar, BearishPattern, ConfirmedDivergence, Pivot, RsiPivotSettings, Sample } from "./model";
import { evaluateLine, trendValue } from "./trendlines";

export function bearishPatterns(
  signals: readonly ConfirmedDivergence[], highs: readonly Pivot[], lows: readonly Pivot[],
  bars: readonly AnalysisBar[], rsi: readonly Sample[], lastFinalized: number, settings: RsiPivotSettings,
): BearishPattern[] {
  const patterns: BearishPattern[] = [];
  for (const { first, second } of signals) {
    const previous = patterns.at(-1);
    const last = previous?.highs.at(-1);
    if (previous && last?.rsi.index === first.rsi.index && last.price.index === first.price.index) {
      previous.highs.push(second);
    } else {
      patterns.push({ highs: [first, second], firstLow: null, support: null, supportEnd: null });
    }
  }

  const lowsByIndex = new Map(lows.map(pivot => [pivot.index, pivot]));
  for (const pattern of patterns) {
    const [first, second] = pattern.highs;
    for (const low of lows) {
      if (low.index > first.rsi.index && low.index < second.rsi.index &&
          (!pattern.firstLow || low.value < pattern.firstLow.value)) pattern.firstLow = low;
    }
    // Use the trough of the next swing. Skipping a lower trough would manufacture rising support.
    const nextHigh = highs.find(pivot => pivot.index > second.rsi.index);
    const nextLow = lows.find(pivot => pivot.index > second.rsi.index);
    if (!pattern.firstLow || !nextLow || (nextHigh && nextLow.index >= nextHigh.index)) continue;
    const through = Math.min(lastFinalized, pattern.firstLow.index + settings.lookback - 1);
    if (!nextLow.confirmedAt || nextLow.confirmedAt.index > through) continue;
    const line = evaluateLine(bars, rsi.slice(0, through + 1), pattern.firstLow, nextLow, lowsByIndex, through, settings, -1);
    if (!line) continue;
    const tracking = trackThirdLow(bars, rsi, line, through, settings);
    const index = tracking?.through ?? line.endedAt?.index ?? through;
    pattern.recovery = tracking?.recovery;
    pattern.support = line;
    pattern.supportEnd = { index, time: bars[index].time, value: trendValue(line, index) };
  }
  return patterns;
}
