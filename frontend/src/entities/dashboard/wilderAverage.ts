export function wilderAverage(values: readonly (number | null)[], period: number): (number | null)[] {
  let count = 0;
  let seed = 0;
  let average: number | null = null;
  return values.map((value) => {
    if (value === null) return null;
    if (average !== null) {
      average = (average * (period - 1) + value) / period;
    } else {
      seed += value;
      if (++count === period) average = seed / period;
    }
    return average;
  });
}
