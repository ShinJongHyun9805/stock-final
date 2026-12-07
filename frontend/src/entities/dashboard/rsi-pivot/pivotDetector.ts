import type { Pivot, PivotSet, RsiPivotSettings, Sample } from "./model";

const DIRECTIONS = { high: 1, low: -1 } as const;

export function detectPivots(
  times: readonly number[],
  values: readonly Sample[],
  kind: Pivot["kind"],
  lastFinalized: number,
  settings: Pick<RsiPivotSettings, "left" | "right" | "minGap">,
): PivotSet {
  const confirmed: Pivot[] = [];
  const candidates: Pivot[] = [];
  const direction = DIRECTIONS[kind];
  for (let index = settings.left; index < values.length; index++) {
    const value = values[index];
    if (value == null || !Number.isFinite(value)) continue;
    const previous = confirmed.at(-1);
    if (previous && index - previous.index < settings.minGap) continue;

    const right = index + settings.right;
    const availableRight = Math.min(right, values.length - 1);
    let isExtreme = true;
    for (let other = index - settings.left; other <= availableRight; other++) {
      if (other === index) continue;
      const neighbor = values[other];
      if (neighbor == null || !Number.isFinite(neighbor) || direction * (value - neighbor) <= 0) {
        isExtreme = false;
        break;
      }
    }
    if (!isExtreme) continue;

    const point = { index, time: times[index], value, kind };
    if (right <= lastFinalized) {
      confirmed.push({ ...point, confirmedAt: { index: right, time: times[right] } });
    } else {
      candidates.push({ ...point, confirmedAt: null });
    }
  }
  return { confirmed, candidates };
}
