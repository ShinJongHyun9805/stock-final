import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test, after } from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";

const output = mkdtempSync(join(tmpdir(), "stock-ranking-test-"));
after(() => rmSync(output, { recursive: true, force: true }));
execFileSync(process.execPath, [
  fileURLToPath(import.meta.resolve("typescript/bin/tsc")),
  "--target", "ES2022", "--module", "commonjs", "--strict", "--skipLibCheck", "--outDir", output,
  fileURLToPath(new URL("../src/entities/ranking/score.ts", import.meta.url)),
], { stdio: "inherit" });
const { analyzeMarket } = (await import(pathToFileURL(join(output, "ranking/analysis.js")))).default;
const { rank, score, criteria } = (await import(pathToFileURL(join(output, "ranking/score.js")))).default;

const dates = Array.from({ length: 201 }, (_, i) => new Date(Date.UTC(2025, 0, i + 1)).toISOString().slice(0, 10));
function series(ticker, step = 1) {
  return { ticker, bars: dates.map((date, i) => {
    const close = 300 + step * i;
    return { date, previousDate: dates[i - 1] ?? null, close, open: close, high: close + 1, low: close - 1, volume: 100 };
  }) };
}
const history = { dates, series: [series("SOXX"), series("IBIT", -1), series("BOTZ")] };
const spy = dates.map(tradeDate => ({ tradeDate, close: 100 }));

test("uses exactly 200 sessions and same-date 20-session SPY returns without lookahead", () => {
  const snapshot = structuredClone(history);
  snapshot.series[0].bars[200].high = null;
  const benchmark = [...spy.slice(0, 199), { tradeDate: dates[199], close: 102 }, { tradeDate: dates[200], close: 500 }];
  const { rows, spyReturn } = analyzeMarket(snapshot, benchmark.reverse(), dates[199]);
  assert.ok(Math.abs(spyReturn - 2) < 1e-8);
  const x = rows[0];
  assert.equal(x.ma200, 399.5);
  assert.equal(x.ma20, 489.5);
  assert.ok(Math.abs(x.excess - ((499 / 479 - 1) * 100 - 2)) < 1e-8);
  assert.equal(x.adx, 100);
  assert.ok(x.plus > x.minus && rows[1].minus > rows[1].plus);
  assert.ok(Math.abs(x.k - 100 * 5 / 6) < 1e-8);
  assert.equal(x.rsi.value, 100);
});

test("ties share a position, and removing the benchmark removes only its points", () => {
  const ranked = rank(analyzeMarket(history, spy).rows);
  assert.deepEqual(ranked.map(x => [x.ticker, x.position]), [["BOTZ", 1], ["SOXX", 1], ["IBIT", 3]]);
  const missing = rank(analyzeMarket(history, spy.filter(x => x.tradeDate !== dates[180])).rows);
  assert.equal(missing[0].parts.spy, null);
  assert.equal(missing[0].total, ranked[0].total - ranked[0].parts.spy);
  assert.equal(ranked[0].sector, "로봇");
});

test("excludes incomplete, invalid or discontinuous series instead of scoring them", () => {
  const damaged = structuredClone(history);
  damaged.series[0].bars[100].open = null;
  damaged.series[1].bars[200].previousDate = dates[198];
  damaged.series[2].bars.splice(12, 1);
  assert.equal(analyzeMarket(damaged, spy).excluded.length, 3);
  assert.equal(analyzeMarket(history, spy, dates[198]).rows.length, 0);
  damaged.series[0].bars[0].open = null;
  damaged.series[0].bars[100] = history.series[0].bars[100];
  assert.equal(analyzeMarket(damaged, spy).rows.length, 1);
});

test("component caps add up to 100, bullish and bearish extremes stay bounded", () => {
  const [up, down] = analyzeMarket(history, spy).rows;
  const best = score({ ...up, cross: 1, excess: 20, rsi: { divergence: 1, direction: 1 } });
  const worst = score({ ...down, turnover: 1, cross: -1, excess: -20, rsi: { divergence: -1, direction: -1 } });
  assert.equal(best.total, 100);
  assert.equal(worst.total, 0);
  for (const [key, { max }] of Object.entries(criteria)) assert.equal(best.parts[key], max);
});
