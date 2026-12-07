import type { AnalysisBar, ConfirmedDivergence, DivergenceSignal, PivotPair, Pivot, Point, PivotSet, RsiPivotAnalysis, RsiPivotSettings, Sample } from "./model";

export function latestDivergenceStatus({ divergence, bearishDivergence }: RsiPivotAnalysis) {
  const statuses: { signal: DivergenceSignal | null; bearish: boolean; time: number }[] = [];
  for (const signal of [divergence.confirmed, bearishDivergence.confirmed, divergence.candidate, bearishDivergence.candidate]) {
    if (signal) statuses.push({
      signal, bearish: signal.first.rsi.kind === "high",
      time: signal.confirmedAt?.time ?? Math.max(signal.second.rsi.time, signal.second.price.time),
    });
  }
  if (bearishDivergence.invalidatedAt) statuses.push({ signal: null, bearish: true, time: bearishDivergence.invalidatedAt.time });
  // A closing event takes precedence over a provisional pivot on the same day.
  return statuses.sort((a, b) => b.time - a.time ||
    Number(a.signal?.confirmedAt === null) - Number(b.signal?.confirmedAt === null)).at(0);
}

export function findDivergence(
  kind: Pivot["kind"],
  bars: readonly AnalysisBar[],
  rsi: readonly Sample[],
  pricePivots: PivotSet,
  rsiPivots: PivotSet,
  start: number,
  lastFinalized: number,
  settings: RsiPivotSettings,
) {
  const bearish = kind === "high";
  const enforceExtreme = bearish || settings.invalidateDivergenceOnLowerLow;
  const confirmedBars = new Set<number>();
  const history: ConfirmedDivergence[] = [];
  let invalidatedAt: Point | null = null;
  let baseline: PivotPair | undefined;
  const availablePrices: Pivot[] = [];
  const availableRsi: Pivot[] = [];
  let priceIndex = 0;
  let rsiIndex = 0;
  let confirmed: DivergenceSignal | null = null;

  for (let index = 0; index <= lastFinalized; index++) {
    while (pricePivots.confirmed[priceIndex]?.confirmedAt?.index === index) {
      availablePrices.push(pricePivots.confirmed[priceIndex++]);
    }
    while (rsiPivots.confirmed[rsiIndex]?.confirmedAt?.index === index) {
      availableRsi.push(rsiPivots.confirmed[rsiIndex++]);
    }

    for (const pivot of availableRsi) {
      if (!follows(pivot, baseline?.rsi)) continue;
      const price = nearestPrice(pivot, availablePrices, baseline?.price, settings.pairingTolerance);
      if (!price) continue;
      const pair = { rsi: pivot, price };
      const windowAtConfirmation = Math.max(0, index + 1 - settings.lookback);
      const signal = comparePivots(kind, baseline, pair, bars, rsi, windowAtConfirmation, index, settings);
      if (signal) {
        const confirmedAt = { index, time: bars[index].time };
        history.push({ ...signal, confirmedAt: { ...confirmedAt, value: rsi[index]! } });
        if (Math.min(signal.first.price.index, signal.first.rsi.index) >= start) {
          confirmed = { ...signal, confirmedAt };
          invalidatedAt = null;
        }
      }
      baseline = pair;
    }

    if (confirmed) {
      const value = bars[index][kind];
      const beyond = bearish ? value > confirmed.second.price.value : value < confirmed.second.price.value;
      const expired = settings.divergenceValidBars !== null && index - confirmed.confirmedAt!.index >= settings.divergenceValidBars;
      if (!Number.isFinite(value) || rsi[index] == null || expired || (enforceExtreme && beyond)) {
        if (enforceExtreme && beyond) invalidatedAt = { index, time: bars[index].time, value };
        confirmed = null;
      } else if (bearish) {
        confirmedBars.add(index);
      }
    }

    const earliestMatch = index - settings.right - settings.pairingTolerance;
    while (availablePrices.length && availablePrices[0].index < earliestMatch) availablePrices.shift();
    while (availableRsi.length && availableRsi[0].index < earliestMatch) availableRsi.shift();
  }

  const last = bars.length - 1;
  const tentativePrices = [...availablePrices, ...pricePivots.candidates];
  const tentativeRsi = [...availableRsi, ...rsiPivots.candidates];
  let candidate: DivergenceSignal | null = null;
  for (const pivot of tentativeRsi) {
    if (!follows(pivot, baseline?.rsi) || last - pivot.index > settings.right + settings.pairingTolerance) continue;
    const price = nearestPrice(pivot, tentativePrices, baseline?.price, settings.pairingTolerance);
    if (!price || (price.confirmedAt && pivot.confirmedAt)) continue;
    const signal = comparePivots(kind, baseline, { price, rsi: pivot }, bars, rsi, start, last, settings);
    if (signal) candidate = signal;
  }
  return { confirmed, candidate, invalidatedAt, confirmedBars, history };
}

function follows(point: Pivot, previous: Pivot | undefined): boolean {
  return !previous || point.index > previous.index;
}

function nearestPrice(rsiPivot: Pivot, prices: readonly Pivot[], previous: Pivot | undefined, tolerance: number): Pivot | undefined {
  let nearest: Pivot | undefined;
  let difference = tolerance + 1;
  for (const price of prices) {
    if (!follows(price, previous)) continue;
    const distance = Math.abs(rsiPivot.index - price.index);
    if (distance < difference || (distance === difference && nearest && price.index < nearest.index)) {
      nearest = price;
      difference = distance;
    }
  }
  return nearest;
}

function comparePivots(
  kind: Pivot["kind"],
  first: PivotPair | undefined,
  second: PivotPair,
  bars: readonly AnalysisBar[],
  rsi: readonly Sample[],
  start: number,
  asOf: number,
  settings: RsiPivotSettings,
): DivergenceSignal | null {
  if (!first || first.price.value <= 0 || second.price.value <= 0) return null;
  if (Math.min(first.rsi.index, first.price.index) < start) return null;
  if (second.price.index - first.price.index < settings.minGap || second.rsi.index - first.rsi.index < settings.minGap) return null;
  const bearish = kind === "high";
  const direction = bearish ? -1 : 1;
  const rsiChange = direction * (second.rsi.value - first.rsi.value);
  const priceChange = direction * (first.price.value - second.price.value) / first.price.value;
  if (rsiChange < (bearish ? settings.minRsiDrop : settings.minRsiRise) ||
      priceChange < (bearish ? settings.minPriceRise : settings.minPriceDrop)) return null;
  for (let index = Math.min(first.rsi.index, first.price.index) + 1; index <= asOf; index++) {
    const value = bars[index][kind];
    if (rsi[index] == null || !Number.isFinite(value)) return null;
    if (index > second.price.index && (bearish ? value > second.price.value :
      settings.invalidateDivergenceOnLowerLow && value < second.price.value)) return null;
  }
  return { first, second, confirmedAt: null };
}
