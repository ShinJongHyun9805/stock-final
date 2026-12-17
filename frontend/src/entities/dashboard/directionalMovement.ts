import { wilderAverage } from "./wilderAverage";

type Value = number | null;
type PriceRange = { high: number; low: number; close: number };

export function calculateDirectionalMovement(bars: readonly PriceRange[], period: number, smoothing: number) {
  const movement = bars.map((bar, index) => {
    const previous = bars[index - 1];
    if (!previous) return { range: null, plus: null, minus: null };
    const up = bar.high - previous.high;
    const down = previous.low - bar.low;
    return {
      range: Math.max(bar.high - bar.low, Math.abs(bar.high - previous.close), Math.abs(bar.low - previous.close)),
      plus: up > 0 && up > down ? up : 0,
      minus: down > 0 && down > up ? down : 0,
    };
  });
  const range = wilderAverage(movement.map((bar) => bar.range), period);
  const plusDi = wilderAverage(movement.map((bar) => bar.plus), period).map((value, index) => percent(value, range[index]));
  const minusDi = wilderAverage(movement.map((bar) => bar.minus), period).map((value, index) => percent(value, range[index]));
  const dx = plusDi.map((plus, index) => {
    const minus = minusDi[index];
    return plus === null || minus === null ? null : percent(Math.abs(plus - minus), plus + minus);
  });
  const adx = wilderAverage(dx, smoothing);
  const adxr = adx.map((current, index) => {
    const previous = adx[index - period];
    return current === null || previous == null ? null : (current + previous) / 2;
  });
  return { plusDi, minusDi, dx, adx, adxr };
}

function percent(numerator: Value, denominator: Value): Value {
  if (numerator === null || denominator === null) return null;
  return denominator === 0 ? 0 : 100 * numerator / denominator;
}
