import type { AnalysisBar, Pivot, Point, RsiPivotSettings, Sample, TouchEvent, Trendline } from "./model";

const PRECISION = 1e-9;

export function trendValue({ start, slope }: Pick<Trendline, "start" | "slope">, index: number): number {
  return start.value + slope * (index - start.index);
}

export function evaluateTrendlines(
  bars: readonly Pick<AnalysisBar, "time">[],
  rsi: readonly Sample[],
  pivots: readonly Pivot[],
  lastFinalized: number,
  settings: RsiPivotSettings,
  direction: 1 | -1,
) {
  let active: Trendline | null = null;
  let provisionalInvalidation: Trendline | null = null;
  const archived: Trendline[] = [];
  const pivotsByIndex = new Map(pivots.map((pivot) => [pivot.index, pivot]));
  for (let end = 1; end < pivots.length; end++) {
    for (let start = 0; start < end; start++) {
      const line = evaluateLine(bars, rsi, pivots[start], pivots[end], pivotsByIndex, lastFinalized, settings, direction);
      if (!line) continue;
      if (line.endedAt) {
        archived.push(line);
      } else if (line.state === "INVALIDATED") {
        if (!provisionalInvalidation || line.score > provisionalInvalidation.score) provisionalInvalidation = line;
      } else if (!active || line.score > active.score ||
          (line.score === active.score && line.end.index > active.end.index)) {
        active = line;
      }
    }
  }
  archived.sort((a, b) => b.endedAt!.index - a.endedAt!.index || b.score - a.score || b.end.index - a.end.index);
  return { active, archived, provisionalInvalidation };
}

export function evaluateLine(
  bars: readonly Pick<AnalysisBar, "time">[],
  rsi: readonly Sample[],
  start: Pivot,
  end: Pivot,
  pivotsByIndex: ReadonlyMap<number, Pivot>,
  lastFinalized: number,
  settings: RsiPivotSettings,
  direction: 1 | -1,
): Trendline | null {
  const formedAt = end.confirmedAt;
  const duration = end.index - start.index;
  const slope = (end.value - start.value) / duration;
  if (!formedAt || duration < settings.minGap || slope * direction >= 0) return null;

  const { touchTolerance, breakoutDistance, approachDistance, minGap, weights } = settings;
  const distanceAt = (index: number) => {
    const value = rsi[index];
    return value == null ? null : direction * (trendValue({ start, slope }, index) - value);
  };
  const crossedAt = (index: number, distance: number, previousDistance: number) =>
    previousDistance >= -PRECISION && distance <= -breakoutDistance + PRECISION &&
    direction * (rsi[index]! - rsi[index - 1]!) > 0;
  const violatesFormation = (index: number, distance: number) => {
    const previous = distanceAt(index - 1);
    return distance < -touchTolerance - PRECISION || (previous !== null && crossedAt(index, distance, previous));
  };
  const anchorTouch = (pivot: Pivot): TouchEvent => ({
    index: pivot.index, time: pivot.time, lastIndex: pivot.index, distance: 0, pivot,
  });
  const touches: TouchEvent[] = [anchorTouch(start)];
  let inZone = true;
  let leftZone = false;
  for (let index = start.index + 1; index < end.index; index++) {
    const distance = distanceAt(index);
    if (distance === null || violatesFormation(index, distance)) return null;
    if (distance > touchTolerance + PRECISION) leftZone = true;
  }
  if (!leftZone) return null;
  touches.push(anchorTouch(end));

  // The anchors are drawn at their own dates. Signals start only when the second anchor is known.
  let contact: TouchEvent | null = touches.at(-1)!;
  for (let index = end.index + 1; index <= formedAt.index; index++) {
    const distance = distanceAt(index);
    if (distance === null || violatesFormation(index, distance)) return null;
    if (index === formedAt.index) break;
    if (inZone && Math.abs(distance) <= touchTolerance + PRECISION) contact.lastIndex = index;
    inZone = Math.abs(distance) <= touchTolerance + PRECISION;
  }

  let state: Trendline["state"] = "TWO_TOUCH";
  let reasons = ["서로 떨어진 두 확정 RSI 피벗을 연결했습니다."];
  let endedAt: Point | null = null;
  let breakoutAt: Point | null = null;
  let followThrough = 0;
  let rejected = false;
  const last = rsi.length - 1;
  for (let index = formedAt.index; index <= last; index++) {
    const distance = distanceAt(index);
    const previousDistance = distanceAt(index - 1);
    const value = rsi[index];
    const previous = rsi[index - 1];
    const point = { index, time: bars[index].time, value: value ?? trendValue({ start, slope }, index) };
    if (distance === null || previousDistance === null || value == null || previous == null) {
      state = "INVALIDATED";
      reasons = ["추세선 검증 구간의 RSI가 비어 있습니다."];
      if (index <= lastFinalized) endedAt = point;
      break;
    }
    const lineValue = trendValue({ start, slope }, index);
    if (lineValue < 0 || lineValue > 100) {
      state = "INVALIDATED";
      reasons = ["추세선이 RSI 범위(0~100)를 벗어났습니다."];
      if (index <= lastFinalized) endedAt = point;
      break;
    }
    const rising = direction * (value - previous) > 0;
    const crossed = crossedAt(index, distance, previousDistance);
    if (crossed && !breakoutAt) {
      breakoutAt = point;
      followThrough = 0;
    } else if (breakoutAt && distance <= -breakoutDistance + PRECISION && index <= lastFinalized) {
      followThrough++;
    } else if (breakoutAt && distance > -breakoutDistance + PRECISION) {
      breakoutAt = null;
    }

    if (breakoutAt) {
      state = "BREAKOUT_CANDIDATE";
      reasons = ["RSI가 저항선을 넘어 돌파 기준에 도달했습니다."];
      if (index <= lastFinalized && followThrough >= settings.breakoutConfirmationBars) {
        state = "BREAKOUT_CONFIRMED";
        reasons = ["돌파 기준을 충족한 봉이 마감됐습니다."];
        endedAt = point;
        break;
      }
      continue;
    }

    if (distance < -touchTolerance - PRECISION) {
      state = "INVALIDATED";
      reasons = ["돌파 성립 조건을 충족하지 않은 채 허용 오차를 벗어났습니다."];
      if (index <= lastFinalized) endedAt = point;
      break;
    }

    const lastTouch = touches.at(-1)!;
    const withinZone = Math.abs(distance) <= touchTolerance + PRECISION;
    if (withinZone) {
      if (!inZone) {
        contact = null;
        if (previousDistance > touchTolerance + PRECISION && index - lastTouch.index >= minGap) {
          contact = { index, time: point.time, lastIndex: index, distance, pivot: null };
          touches.push(contact);
        }
      }
      if (contact) {
        contact.lastIndex = index;
        if (Math.abs(distance) < Math.abs(contact.distance)) contact.distance = distance;
      }
    } else if (inZone) {
      if (contact && touches.length >= 3 && index <= lastFinalized && !rising) rejected = true;
      contact = null;
    }
    inZone = withinZone;

    const third = touches[2];
    if (third) {
      const pivot = pivotsByIndex.get(index - settings.right);
      if (pivot?.confirmedAt?.index === index && pivot.index >= third.index && pivot.index <= third.lastIndex) third.pivot = pivot;
      if (third.pivot) {
        state = "THIRD_TOUCH_CONFIRMED";
        reasons = ["세 번째 터치 구간에서 RSI 피벗이 확정됐습니다."];
      } else if (rejected) {
        state = "THIRD_TOUCH_REJECTED";
        reasons = ["세 번째 터치 이후 RSI가 내려가며 터치 범위를 벗어났습니다."];
      } else {
        state = "THIRD_TOUCH_CONTACT";
        reasons = ["RSI가 세 번째 독립 터치 범위에 진입했습니다."];
      }
    } else if (touches.length === 2 && distance > touchTolerance + PRECISION &&
        distance <= approachDistance + PRECISION && distance < previousDistance && rising && index - lastTouch.index >= minGap) {
      state = "APPROACHING_THIRD_TOUCH";
      reasons = ["RSI가 상승하고 저항선과의 거리가 줄며 접근 범위에 진입했습니다."];
    } else {
      state = "TWO_TOUCH";
      reasons = ["서로 떨어진 두 확정 RSI 피벗을 연결했습니다."];
    }
  }

  const error = touches.reduce((total, touch) => total + Math.abs(touch.distance), 0) / touches.length;
  const age = (endedAt?.index ?? last) - touches.at(-1)!.index;
  const score = touches.length * weights.touches - error * weights.error +
    duration / settings.lookback * weights.duration + (1 - age / settings.lookback) * weights.recency;
  return {
    start, end, slope, intercept: start.value - slope * start.index,
    formedAt, touches, score, state, endedAt, breakoutAt, reasons,
  };
}
