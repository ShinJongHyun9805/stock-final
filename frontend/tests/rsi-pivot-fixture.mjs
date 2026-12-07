const DAY = 86_400_000;

const PATTERN = [53, 55, 60, 70, 63, 55, 44, 35, 45, 54, 58, 62, 55, 49, 40, 45, 51, 53, 54.5, 54.4, 50, 47, 45, 44];

function wilderFixture(rsiValues, endDate = "2026-07-10") {
  const closes = Array.from({ length: 15 }, (_, index) => 1_000 + index % 2 * 2);
  let gain = 1;
  let loss = 1;
  for (const rsi of rsiValues) {
    const ratio = rsi / (100 - rsi);
    const delta = ratio >= gain / loss ? (ratio * loss - gain) * 13 : -(gain / ratio - loss) * 13;
    gain = (gain * 13 + Math.max(delta, 0)) / 14;
    loss = (loss * 13 + Math.max(-delta, 0)) / 14;
    closes.push(closes.at(-1) + delta);
  }
  const end = Date.parse(`${endDate}T00:00:00Z`);
  return closes.map((close, index) => ({
    tradeDate: new Date(end - (closes.length - 1 - index) * DAY).toISOString().slice(0, 10),
    open: close, high: close + 2, low: close - (index === 23 ? 30 : index === 30 ? 65 : 2),
    close, volume: 1_000, currency: "USD",
  }));
}

export { PATTERN, wilderFixture };
