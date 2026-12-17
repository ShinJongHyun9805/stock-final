import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test, after } from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";

const output = mkdtempSync(join(tmpdir(), "stock-backtest-test-"));
after(() => rmSync(output, { recursive: true, force: true }));
execFileSync(process.execPath, [
  fileURLToPath(import.meta.resolve("typescript/bin/tsc")),
  "--target", "ES2022", "--module", "commonjs", "--strict", "--skipLibCheck", "--outDir", output,
  fileURLToPath(new URL("../src/entities/backtest/engine.ts", import.meta.url)),
], { stdio: "inherit" });
const { simulate } = (await import(pathToFileURL(join(output, "backtest/engine.js")))).default;
const { buildHistory } = (await import(pathToFileURL(join(output, "backtest/history.js")))).default;
const { groups } = (await import(pathToFileURL(join(output, "barometer/turnover-map.js")))).default;

function fixture() {
  const dates = Array.from({length:202}, (_,i) => new Date(Date.UTC(2025,0,i+1)).toISOString().slice(0,10));
  const series = groups.flatMap(g => g.tickers).map(ticker => ({ ticker, bars: dates.map((date,i) => {
    const close = 400 + i * (ticker === "SOXX" ? -1 : 1);
    return {date, previousDate: dates[i-1], open:close, close, high:close+1, low:close-1, volume:100+i*10};
  }) }));
  return {dates,series};
}

test("200-session warmup, no SPY, future candles cannot change a signal", () => {
  const data = fixture();
  const days = buildHistory(data);
  assert.equal(days[0].rotation,null);
  assert.equal(days[1].rotation.from.sector,"반도체");
  assert.equal(days[198].ranking.length,0);
  assert.equal(days[199].ranking.length,27);
  assert.ok(days[199].ranking.every(r=>r.parts.spy===null && r.total<=90));
  data.series[0].bars[200].volume *= 50;
  assert.deepEqual(buildHistory(data)[199],days[199]);
  data.series[0].bars[200].previousDate = null;
  assert.throws(()=>buildHistory(data),/일봉 오류/);
});

const sample = [1,80,120,50].map((close,i)=>({
  date:"2025-01-0"+(i+1), ranking:[{ticker:"A",position:1}],
  prices:{A:{open:100,close}}, rotation:null,
}));
const near = (actual,expected) => assert.ok(Math.abs(actual-expected)<1e-10);
test("next open entry, mark daily drawdown, no partial final block",()=>{
  const result = simulate(sample,"top",2,0);
  near(result.total,0.2);
  near(result.mdd,-0.2);
  assert.equal(result.trades[0].entry,"2025-01-02");
  assert.equal(result.trades[0].exit,"2025-01-03");
  assert.equal(result.blocks,1);
  assert.equal(result.winRate,1);
});
test("both sides incur costs and independent blocks compound",()=>{
  const result = simulate(sample,"all",1,10);
  near(result.total,0.8*1.2*0.5*(0.999/1.001)**3-1);
  assert.equal(result.trades.length,3);
  assert.equal(result.winRate,1/3);
  const flat = simulate([sample[0],{...sample[1],prices:{A:{open:80,close:80}}}],"all",1,10);
  near(flat.costs,-flat.total);
});
test("no arrow keeps cash and combined strategy intersects the signal-day rank",()=>{
  const cash = simulate(sample,"rotation",1);
  assert.equal(cash.total,0);
  assert.equal(cash.winRate,null);
  assert.equal(cash.costs,0);
  const days = structuredClone(sample);
  days[0].rotation = {to:{tickers:["A","B"]}};
  days[0].ranking.push({ticker:"B",position:6});
  days[1].ranking = [];
  const result = simulate(days,"combined",1,0);
  assert.deepEqual(result.trades[0].picks,["A"]);
  near(result.total,-0.2);
  assert.equal(result.trades.length,1);
});
test("invalid settings or missing full holding period fail explicitly",()=>{
  assert.throws(()=>simulate(sample,"top",0));
  assert.throws(()=>simulate(sample,"top",1,-1));
  assert.throws(()=>simulate(sample,"top",4));
});
