export const periods = [5, 20, 60] as const;
export type Period = typeof periods[number];
export type Source = Period | 0;
export const sourceName = (p: Source) => p ? p + "이평" : "캔들";
export type Stage = "형성 중" | "후보" | "경계" | "완성" | "경계 해제" | "기간 만료";
export interface DoubleTop {
  first: number;
  valley: number;
  second: number;
  forming: number;
  candidate?: number;
  warning?: number;
  completed?: number;
  invalidated?: number;
  expired?: number;
}

export function stageOf(t: DoubleTop): Stage {
  if (t.expired != null) return "기간 만료";
  if (t.invalidated != null) return "경계 해제";
  if (t.completed != null) return "완성";
  if (t.warning != null) return "경계";
  return t.candidate != null ? "후보" : "형성 중";
}

export function stageIndex(t: DoubleTop) {
  return t.expired ?? t.invalidated ?? t.completed ?? t.warning ?? t.candidate ?? t.forming;
}

export function milestones(t: DoubleTop): [Stage, number | undefined][] {
  return [["형성 중", t.forming], ["후보", t.candidate], ["경계", t.warning],
    ["완성", t.completed], ["경계 해제", t.invalidated], ["기간 만료", t.expired]];
}

export function sma(closes: number[], period: Period) {
  return closes.map((_, i) => {
    if (i < period - 1) return NaN;
    let sum = 0;
    for (let j = i - period + 1; j <= i; j++) sum += closes[j];
    return Number((sum / period).toPrecision(13));
  });
}

// Use only the bars seen so far. A rising right leg is provisional until it turns.
export function detectTops(line: number[], bars?: { low: number; close: number }[]) {
  const history: DoubleTop[] = [];
  const swing = bars ? 0.03 : 0.008;
  const low = (i: number) => bars ? bars[i].low : line[i];
  let peak = -1;
  let first = -1;
  let valley = -1;
  let active: DoubleTop | undefined;
  for (let i = 1; i < line.length; i++) {
    const value = line[i];
    const previous = line[i - 1];
    if (!Number.isFinite(previous)) continue;

    if (active) {
      const t = active;
      if (i - t.second > 30 || (i - t.first > 60 && t.warning == null)) {
        t.expired = i;
        active = undefined;
      } else if (value > line[t.second] && (t.warning != null ||
        value > line[t.first] + (line[t.first] - low(t.valley)))) {
        t.invalidated = i;
        active = undefined;
      } else {
        if (value > line[t.second]) t.second = i;
        if (value < line[t.second] && (t.candidate != null || value <= line[t.second] * (1 - swing))) t.warning ??= i;
        if ((bars ? bars[i].close : value) < low(t.valley)) {
          t.completed = i;
          active = undefined;
        }
      }
    }

    // A small dip can warn without replacing the larger swing's left peak.
    if (peak >= 0 && value <= line[peak] * (1 - swing)) {
      first = peak;
      peak = -1;
      valley = first + 1;
      for (let j = valley + 1; j <= i; j++) if (low(j) < low(valley)) valley = j;
    }
    if (value > previous && (peak < 0 || value > line[peak])) peak = i;
    if (first >= 0 && i - first <= 60) {
      if (low(i) < low(valley)) valley = i;
      if (!active && i > valley && value > previous && value >= low(valley) * (1 + swing)
        && value <= line[first] + (line[first] - low(valley))) {
        active = { first, valley, second: i, forming: i };
        history.push(active);
        first = -1;
      }
    }
    if (active && active.warning == null && active.candidate == null) {
      const base = low(active.valley);
      const recovery = (value - base) / (line[active.first] - base);
      const risingThree = i - active.valley >= 3 && value > previous &&
        previous > line[i - 2] && line[i - 2] > line[i - 3];
      if (recovery >= 0.75 || risingThree) {
        active.candidate = i;
      }
    }
  }
  return history;
}

export function projectFive(closes: number[], assumed: number) {
  if (closes.length < 5) return null;
  const threshold = closes[closes.length - 5];
  const sum = closes.slice(-4).reduce((a, b) => a + b, 0);
  return {
    threshold, current: (sum + threshold) / 5, next: (sum + assumed) / 5,
    direction: assumed > threshold ? "상승" : assumed < threshold ? "하락" : "수평",
  };
}

export function nextWeekday(day: string) {
  const date = new Date(day);
  do date.setUTCDate(date.getUTCDate() + 1);
  while ([0, 6].includes(date.getUTCDay()));
  return date.toISOString().slice(0, 10);
}
