interface Candle {
  time: number;
  open: number;
  high: number;
  low: number;
  close: number;
}

// 11강의 '주변보다 긴 몸통'을 비교하기 위한 앱 초기값.
const BASELINE = 20;
const LOOKBACK = 60;
const BODY_MULTIPLE = 2;
const BODY_SHARE = 0.6;

export interface BullishMidpoint {
  index: number;
  time: number;
  price: number;
  nextOpen: number;
  defendedAt?: number;
  brokenAt?: number;
  pending?: "below" | "recovered";
}

export function bullishMidpoint(bars: readonly Candle[], completedThrough: number): BullishMidpoint | undefined {
  let latestBreak: BullishMidpoint | undefined;
  const start = Math.max(BASELINE, bars.length - LOOKBACK);
  for (let i = bars.length - 2; i >= start; i--) {
    const { time, open, close, high, low } = bars[i];
    const body = close - open;
    if (time > completedThrough || body <= 0 || body < (high - low) * BODY_SHARE) continue;
    const price = (open + close) / 2;
    const nextOpen = bars[i + 1].open;
    if (nextOpen <= price) continue;

    let total = 0;
    for (let j = i - BASELINE; j < i; j++) total += Math.abs(bars[j].close - bars[j].open);
    if (body < BODY_MULTIPLE * total / BASELINE) continue;

    const level: BullishMidpoint = { index: i, time, price, nextOpen };
    for (let j = i + 1; j < bars.length; j++) {
      const bar = bars[j];
      if (bar.time > completedThrough) {
        if (bar.low <= price) level.pending = bar.close < price ? "below" : "recovered";
        continue;
      }
      if (bar.close < price) {
        level.brokenAt = bar.time;
        break;
      }
      if (bar.low <= price) level.defendedAt = bar.time;
    }
    if (level.brokenAt === undefined) return level;
    if (latestBreak?.brokenAt === undefined || level.brokenAt > latestBreak.brokenAt) latestBreak = level;
  }
  return latestBreak;
}
