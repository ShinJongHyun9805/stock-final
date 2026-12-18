// Run from frontend with node scripts/compare-rsi.mjs [ticker] [--details].
import { execFileSync } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const out = mkdtempSync(join(tmpdir(), "compare-rsi-"));
try {
  execFileSync(process.execPath, [require.resolve("typescript/bin/tsc"), "--target", "ES2022", "--module",
    "commonjs", "--strict", "--skipLibCheck", "--outDir", out, "src/entities/dashboard/rsi-pivot/analyze.ts"]);
  const { calculateWilderRsi } = require(join(out, "rsi-pivot/analyze.js"));
  const { detectPivots } = require(join(out, "rsi-pivot/pivotDetector.js"));
  const { RSI_PIVOT_SETTINGS: settings } = require(join(out, "rsi-pivot/model.js"));
  const sql = `SELECT json_build_object('ticker',ticker,'bars',json_agg(json_build_object(
    'date',trade_date,'close',close_price) ORDER BY trade_date))
    FROM etf_price JOIN etf USING(etf_id) WHERE active GROUP BY ticker ORDER BY ticker`;
  const data = execFileSync("docker", ["compose", "exec", "-T", "postgres", "psql", "-XAt", "-U", "stock",
    "-d", "stock", "-c", sql], { encoding: "utf8", maxBuffer: 8 * 1024 * 1024 });
  const filter = process.argv.slice(2).find(arg => arg !== "--details")?.toUpperCase();
  const series = data.trim().split("\n").filter(Boolean).map(line => JSON.parse(line))
    .filter(s => !filter || s.ticker === filter);
  if (!series.length) throw Error("No matching ETF history");

  function replay(dates, values, radius) {
    const times = dates.map(date => Date.parse(date));
    const events = new Map();
    const pending = new Set();
    for (let i = 0; i < dates.length; i++) {
      const { candidates, confirmed } = detectPivots(times.slice(0, i+1), values.slice(0, i+1), "low", i,
        { left: radius, right: radius, minGap: settings.minGap });
      const active = new Set(candidates.map(p => p.index));
      for (const index of pending) {
        if (active.has(index)) continue;
        const pivot = confirmed.find(p => p.index === index);
        if (pivot && pivot.confirmedAt.time !== times[i]) throw Error("Unexpected confirmation date");
        events.set(index, { state: pivot ? "confirmed" : "cancelled", date: dates[i] });
        pending.delete(index);
      }
      for (const index of active) {
        pending.add(index);
        events.set(index, { state: "pending" });
      }
    }
    return events;
  }

  const totals = [5, 7].map(width => ({ width, confirmed: 0, cancelled: 0, pending: 0, exclusive: 0 }));
  let shared = 0;
  for (const { ticker, bars } of series) {
    const dates = bars.map(b => b.date);
    // Wilder smoothing uses only the current and preceding closes.
    const values = calculateWilderRsi(bars, settings.rsiPeriod);
    const runs = [2, 3].map(radius => replay(dates, values, radius));
    dates.forEach((date, index) => {
      const pair = runs.map(run => run.get(index));
      if (!pair.some(Boolean)) return;
      const both = pair.every(e => e?.state === "confirmed");
      if (both) shared++;
      pair.forEach((event, i) => {
        if (!event) return;
        totals[i][event.state]++;
        if (!both && event.state === "confirmed") totals[i].exclusive++;
      });
      if (process.argv.includes("--details")) console.log(ticker, date, values[index].toFixed(2),
        ...pair.map(e => e ? [e.state, e.date].join(" ") : "absent"));
    });
  }
  console.log({ tickers: series.length, bars: series.reduce((n,s) => n+s.bars.length, 0), shared, totals });
} finally {
  rmSync(out, { recursive: true, force: true });
}
