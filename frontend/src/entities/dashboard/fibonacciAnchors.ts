import type { AnalysisBar, Pivot } from "./rsi-pivot/model";

export const FIBONACCI_ANCHORS = { peak: "A", bottom: "B", rebound: "C" } as const;
export type AnchorKey = keyof typeof FIBONACCI_ANCHORS;
type SavedPoint = Pick<Pivot, "time" | "value">;
export type ManualAnchors = Partial<Record<AnchorKey, SavedPoint>>;
type ChartAnchors = Partial<Record<AnchorKey, Pivot | undefined>>;

function validate(points: ManualAnchors) {
  const { peak, bottom, rebound } = points;
  if (peak && bottom && (peak.time >= bottom.time || peak.value <= bottom.value))
    return "A는 B보다 앞선 봉이어야 하고, A의 고가는 B의 저가보다 높아야 합니다.";
  if (bottom && rebound && (bottom.time >= rebound.time || bottom.value >= rebound.value))
    return "C는 B보다 뒤의 봉이어야 하고, C의 고가는 B의 저가보다 높아야 합니다.";
  if (peak && rebound && peak.time >= rebound.time) return "C는 A보다 뒤의 봉이어야 합니다.";
}

export function parseManualAnchors(raw: string): ManualAnchors {
  const parsed = JSON.parse(raw);
  const points: ManualAnchors = {};
  for (const key of Object.keys(FIBONACCI_ANCHORS) as AnchorKey[]) {
    const point = parsed[key];
    if (point === undefined) continue;
    if (!Number.isSafeInteger(point?.time) || !Number.isFinite(point.value) || point.value <= 0) {
      throw new Error("Invalid Fibonacci anchor");
    }
    points[key] = { time: point.time, value: point.value };
  }
  if (!Object.keys(points).length || validate(points)) throw new Error("Invalid Fibonacci wave");
  return points;
}

export function moveFibonacciAnchor(current: ManualAnchors, key: AnchorKey, bar: AnalysisBar) {
  const points: ManualAnchors = {};
  for (const name of Object.keys(FIBONACCI_ANCHORS) as AnchorKey[]) {
    const p = current[name];
    if (p) points[name] = { time: p.time, value: p.value };
  }
  points[key] = { time: bar.time, value: key === "bottom" ? bar.low : bar.high };
  return { points, error: validate(points) };
}

export function locateManualAnchors(points: ManualAnchors, bars: readonly AnalysisBar[]): ChartAnchors {
  const result: ChartAnchors = {};
  for (const key of Object.keys(FIBONACCI_ANCHORS) as AnchorKey[]) {
    const point = points[key];
    if (!point) continue;
    const index = bars.findIndex(bar => bar.time === point.time);
    if (index >= 0) result[key] = { ...point, index, kind: key === "bottom" ? "low" : "high", confirmedAt: null };
  }
  return result;
}
