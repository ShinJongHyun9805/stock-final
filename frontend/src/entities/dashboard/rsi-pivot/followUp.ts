import {
  SHORT_STOCHASTIC_PERIODS,
  type AnalysisBar, type L3Recovery, type BreakdownFollowUp, type BreakoutFollowUp, type BreakoutStochastic, type Point,
  type RsiPivotSettings, type Sample, type SupportFollowUp, type Trendline,
} from "./model";
import { trendValue } from "./trendlines";

type TrackingSettings = Pick<RsiPivotSettings, "touchTolerance" | "breakoutDistance" | "minGap" |
  "maxL3BreakDepth" | "maxL3RecoveryBars">;

// Only the first break of the third visit can qualify. The low is known as a
// recovery candidate on the recovery close, never on the earlier low itself.
export function trackThirdLow(
  bars: readonly AnalysisBar[], rsi: readonly Sample[], line: Trendline,
  lastFinalized: number, settings: TrackingSettings,
): { through: number; recovery?: L3Recovery } | undefined {
  const broken = line.endedAt;
  if (!broken || broken.index - line.end.index < settings.minGap || line.touches.length > 3) return;

  const third = line.touches[2];
  if (third && third.lastIndex < broken.index - 1) return;
  const start = third?.index ?? broken.index;
  const before = distanceFromLine(line, rsi[start - 1], start - 1);
  if (before === null || before <= settings.touchTolerance) return;

  let low = broken;
  const through = Math.min(lastFinalized, broken.index + settings.maxL3RecoveryBars);
  for (let i = start; i <= through; i++) {
    const value = rsi[i];
    const distance = distanceFromLine(line, value, i);
    if (value == null || distance === null || distance < -settings.maxL3BreakDepth) return;
    if (i > broken.index && distance >= settings.breakoutDistance) {
      return { through: i, recovery: { l3Candidate: low, event: { index: i, time: bars[i].time, value } } };
    }
    if (value < low.value) low = { index: i, time: bars[i].time, value };
  }
  return { through };
}

export function followSupport(
  bars: readonly AnalysisBar[], rsi: readonly Sample[], active: Trendline | null, archived: readonly Trendline[],
  lastFinalized: number, settings: TrackingSettings,
): SupportFollowUp | null {
  const { touchTolerance } = settings;
  const broken = archived.find((line) => {
    const end = line.endedAt;
    if (!end) return false;
    const distance = distanceFromLine(line, rsi[end.index], end.index);
    return distance !== null && (line.state === "BREAKOUT_CONFIRMED" || distance < -touchTolerance) &&
      distanceFromLine(line, rsi.at(-1) ?? null, bars.length - 1) !== null;
  });
  // A newer visit on the active support must not be masked by an old line's recovery.
  if (active && broken?.endedAt && active.events.length && active.formedAt.index <= broken.endedAt.index) {
    const current = trackSupport(bars, rsi, active, lastFinalized, settings);
    const previous = trackSupport(bars, rsi, broken, lastFinalized, settings);
    if (current && (!previous || current.event.index >= previous.event.index)) return current;
    return previous;
  }
  if (active && (!broken?.endedAt || active.formedAt.index > broken.endedAt.index)) {
    const current = trackSupport(bars, rsi, active, lastFinalized, settings);
    if (current || !broken?.endedAt || active.end.index < broken.endedAt.index) return current;
    // The recovery low can itself anchor a new line on the recovery close.
    const previous = trackSupport(bars, rsi, broken, lastFinalized, settings);
    return previous?.l3Candidate?.index === active.end.index ? previous : null;
  }
  return broken ? trackSupport(bars, rsi, broken, lastFinalized, settings) : null;
}

function trackSupport(
  bars: readonly AnalysisBar[], rsi: readonly Sample[], line: Trendline,
  lastFinalized: number, settings: TrackingSettings,
): SupportFollowUp | null {
  const { touchTolerance, breakoutDistance, minGap } = settings;
  const recordedTouches = new Set(line.touches.slice(2).map(({ index }) => index));
  let lastTouch = line.end.index;
  let previousDistance = distanceFromLine(line, rsi[line.formedAt.index], line.formedAt.index);
  let followUp: SupportFollowUp | null = null;
  for (let index = line.formedAt.index + 1; index < bars.length; index++) {
    const value = rsi[index];
    const distance = distanceFromLine(line, value, index);
    if (distance === null || value == null) return null;

    const event = { index, time: bars[index].time, value };
    const finalized = index <= lastFinalized;
    const touched = recordedTouches.has(index) || (line.endedAt != null && index > line.endedAt.index &&
      previousDistance !== null && previousDistance > touchTolerance &&
      Math.abs(distance) <= touchTolerance && index - lastTouch >= minGap);
    previousDistance = distance;

    if (finalized && (distance < -touchTolerance || line.endedAt?.index === index)) {
      if (followUp?.state !== "BROKEN") followUp = { line, state: "BROKEN", event, finalized };
    } else if (followUp?.state === "BROKEN") {
      if (finalized && distance >= breakoutDistance) {
        const l3Candidate: Point | undefined = line.endedAt?.index === followUp.event.index
          ? trackThirdLow(bars, rsi, line, index, settings)?.recovery?.l3Candidate
          : undefined;
        followUp = { line, state: "RECOVERED", event, finalized, l3Candidate };
      }
    } else if (touched) {
      lastTouch = index;
      followUp = { line, state: "TOUCH", event, finalized };
    } else if (finalized && followUp?.state === "TOUCH" && distance > touchTolerance) {
      followUp = { line, state: "REBOUNDED", event, finalized };
    }
    if (!finalized) break;
  }
  return followUp;
}

export function followBreakout(
  bars: readonly AnalysisBar[], rsi: readonly Sample[], line: Trendline | undefined,
  lastFinalized: number, touchTolerance: number,
): BreakoutFollowUp | null {
  const confirmedAt = line?.endedAt;
  if (!line || !confirmedAt) return null;

  const progress = followCrossing(bars, rsi, line, confirmedAt, lastFinalized, touchTolerance, 1);
  return {
    ...progress, confirmedAt, confirmationClose: bars[confirmedAt.index].close,
    pricePeak: priceExtremeAfter(bars, confirmedAt.index, lastFinalized, "high"),
  };
}

export function followBreakdown(
  bars: readonly AnalysisBar[], rsi: readonly Sample[], archived: readonly Trendline[], confirmedBars: ReadonlySet<number>,
  lastFinalized: number, tolerance: number,
) {
  let followUp: BreakdownFollowUp | null = null;
  let supportBreakAt: Point | null = null;
  // Archived lines are ordered by break date, then by line score.
  for (const line of archived) {
    const end = line.endedAt;
    if (!end || end.index > lastFinalized) continue;
    const distance = distanceFromLine(line, rsi[end.index], end.index);
    if (distance === null || distance >= 0 ||
        (line.state !== "BREAKOUT_CONFIRMED" && distance >= -tolerance)) continue;
    if (!followUp) {
      const progress = followCrossing(bars, rsi, line, end, lastFinalized, tolerance, -1);
      followUp = {
        line, confirmedAt: end, state: progress.state === "FAILED" ? "RECOVERED" : progress.state,
        event: progress.event, confirmationClose: bars[end.index].close,
        priceLow: priceExtremeAfter(bars, end.index, lastFinalized, "low"),
      };
    }
    if (confirmedBars.has(end.index)) {
      supportBreakAt = end;
      break;
    }
  }
  return { followUp, supportBreakAt };
}

function followCrossing(
  bars: readonly AnalysisBar[], rsi: readonly Sample[], line: Trendline, confirmedAt: Point,
  lastFinalized: number, tolerance: number, direction: 1 | -1,
) {
  let state: BreakoutFollowUp["state"] = "WAITING";
  let event: BreakoutFollowUp["event"] = confirmedAt;
  let through = event;
  for (let index = confirmedAt.index + 1; index < bars.length; index++) {
    const { time } = bars[index];
    const distance = distanceFromLine(line, rsi[index], index);
    if (distance === null) {
      if (index <= lastFinalized) {
        state = "ENDED";
        event = { index, time };
      }
      break;
    }
    through = { index, time };
    if (index > lastFinalized) break;
    const margin = direction * distance;
    if (margin < -tolerance) {
      state = "FAILED";
      event = through;
      break;
    }
    if (state === "WAITING" && margin >= 0) {
      state = "HOLDING";
      event = through;
    }
  }
  return { state, event, through };
}

function priceExtremeAfter(
  bars: readonly AnalysisBar[], confirmedIndex: number, lastFinalized: number, kind: "high" | "low",
): BreakoutFollowUp["pricePeak"] {
  let extreme: BreakoutFollowUp["pricePeak"] = null;
  for (let index = confirmedIndex + 1; index < bars.length; index++) {
    const value = bars[index][kind];
    if (Number.isFinite(value) && (!extreme || (kind === "high" ? value > extreme.value : value < extreme.value))) {
      extreme = { index, time: bars[index].time, value, finalized: index <= lastFinalized };
    }
  }
  return extreme;
}

function distanceFromLine(line: Trendline, rsi: Sample, index: number): number | null {
  const level = trendValue(line, index);
  return rsi == null || level < 0 || level > 100 ? null : rsi - level;
}

export function breakoutStochastic(
  bars: readonly AnalysisBar[], breakoutAt: Point | null | undefined, lastFinalized: number,
): BreakoutStochastic | null {
  if (!breakoutAt) return null;
  const { index, time } = breakoutAt;
  const previous = shortStochasticK(bars, index - 1);
  const value = shortStochasticK(bars, index);
  return previous === null || value === null ? null : { time, previous, value, finalized: index <= lastFinalized };
}

export function shortStochasticK(bars: readonly AnalysisBar[], index: number): number | null {
  const { kLength, kSmoothing } = SHORT_STOCHASTIC_PERIODS;
  if (index < kLength + kSmoothing - 2) return null;
  let total = 0;
  for (let end = index - kSmoothing + 1; end <= index; end++) {
    let high = -Infinity;
    let low = Infinity;
    for (let start = end - kLength + 1; start <= end; start++) {
      high = Math.max(high, bars[start].high);
      low = Math.min(low, bars[start].low);
    }
    const close = bars[end].close;
    if (!Number.isFinite(high) || !Number.isFinite(low) || !Number.isFinite(close)) return null;
    total += high === low ? 50 : 100 * (close - low) / (high - low);
  }
  return total / kSmoothing;
}
