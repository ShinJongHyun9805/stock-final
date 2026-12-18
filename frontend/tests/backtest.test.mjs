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
  fileURLToPath(new URL("../src/entities/backtest/touch-study.ts", import.meta.url)),
  fileURLToPath(new URL("../src/entities/backtest/day-study.ts", import.meta.url)),
], { stdio: "inherit" });
const { simulate, dayTradeReport } = (await import(pathToFileURL(join(output, "backtest/engine.js")))).default;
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

const { compare } = (await import(pathToFileURL(join(output, "backtest/engine.js")))).default;
test("trend leaves unused slots in cash and buys at next open",()=>{
  const days = buildHistory(fixture());
  for (const [i,d] of days.entries()) {
    for (const [ticker,p] of Object.entries(d.prices)) {
      p.open = 100;
      p.close = i >= 200 ? 150 : ticker === "SOXX" && i === 199 ? 120 : 100;
    }
  }
  const [r] = compare(days,0);
  near(r.trend.total,0.1);
  near(r.hold.total,0.5);
  assert.equal(r.starts,2);
});
test("constant holdings incur only entry and exit fees across rebalance dates",()=>{
  const days = buildHistory(fixture());
  for (const [i,d] of days.entries()) for (const p of Object.values(d.prices)) {
    p.close = i < 199 ? 90 : 100;
    p.open = 100;
  }
  while (days.length < 225) days.push(days.at(-1));
  const [r] = compare(days,10);
  near(r.trend.total,0.999/1.001-1);
  near(r.hold.total,r.trend.total);
  near(r.trend.costs,-r.trend.total);
});

test("day trades use previous close signals and report net won and peak losses", () => {
  const days = structuredClone(sample);
  for (const [i,d] of days.entries()) {
    d.date = ["2025-01-01","2025-01-02","2025-01-03","2026-01-02"][i];
    d.ranking[0].parts = {rsi:i===1 ? 25 : 12,trend:15,stoch:i===0 ? 15 : 0};
  }
  const rsi = simulate(days,"rsi",1,0);
  const rebound = simulate(days,"rebound",1,0);
  assert.equal(rsi.trades.length,1);
  assert.equal(rsi.trades[0].entry,days[2].date);
  const rows = dayTradeReport([rsi,rebound,{...rsi,cagr:0.2,mdd:-0.1},{...rsi,cagr:0.25,mdd:-0.11}]);
  assert.equal(rows[0].profit,2_000_000);
  assert.equal(rows[1].profit,-2_000_000);
  assert.equal(rows[2].status,"종가 기준 충족");
  assert.equal(rows[3].status,"미달");
});

const { rotationStudy } = (await import(pathToFileURL(join(output, "backtest/rotation-study.js")))).default;
test("rotation filters use previous day, split by fill, never select on test returns", () => {
  const days = Array.from({length:34},(_,i) => ({
    date:new Date(Date.UTC(2025,11,1+i)).toISOString().slice(0,10),
    prices:{A:{open:100,close:i===31?90:101}},
    ranking:[{ticker:"A",position:i===31?5:6}],
    rotation:{to:{tickers:["A"],rate:i%2?1:2,growth:i%2?50:100}},
  }));
  const study = rotationStudy(days,0);
  assert.equal(study.rows.find(r=>r.selected).label,"5위 이내 ETF 없음");
  assert.equal(study.rows[0].train.count,30);
  assert.equal(study.rows[0].test.count,3);
  near(study.rows[0].test.withoutBest,0.9*1.01-1);
  near(study.rows[8].test.total,0.9*1.01-1);
  assert.equal(study.rows[2].test.count,1);
  assert.equal(study.rows[3].test.count,2);
  assert.equal(study.rows[5].test.count,1);
  assert.equal(study.rows[6].test.count,2);
  days[32].prices.A.close = 300;
  assert.equal(rotationStudy(days,0).rows[8].selected,true);
  assert.equal(rotationStudy(days.slice(0,31),0),null);
});

const { touchStudy } = (await import(pathToFileURL(join(output,"backtest/touch-study.js")))).default;
const { newTouch, fourthContext } = (await import(pathToFileURL(join(output,"ranking/analysis.js")))).default;
test("confirm second low without backdating, count only first contact, ignore broken lines",()=>{
  const line = {formedAt:{index:8},end:{index:5},touches:[{index:0},{index:5}]};
  assert.equal(newTouch(line,5),0);
  assert.equal(newTouch(line,8,9),0);
  assert.equal(newTouch(line,9,9),2);
  line.touches.push({index:11,lastIndex:12});
  assert.equal(newTouch(line,11),3);
  assert.equal(newTouch(line,12),0);
  line.touches.push({index:17});
  assert.equal(newTouch(line,17),4);
  line.endedAt = {index:17};
  assert.equal(newTouch(line,17),0);
  const bars = Array.from({length:18},(_,i)=>({date:String(i),high:[5,11,17].includes(i)?999:i}));
  assert.deepEqual(fourthContext(bars,line),{thirdDate:"11",priorHigh:10,reboundHigh:16});
});
test("touch returns use next open, equal weights, cash days and only completed horizons",()=>{
  const days = sample.map((d,i)=>({...d,prices:{...d.prices,B:{open:100,close:100}},
    touches:i===0||i===3?["A","B"].map(ticker=>({ticker,divergence:2,support:0})):[]}));
  const [row] = touchStudy(days,5);
  assert.equal(row.signals,2);
  assert.equal(row.sessions,1);
  near(row.total,0.9*0.9995/1.0005-1);
  near(row.horizons[0].mean,row.total);
  near(row.horizons[1].mean,0.75*0.9995/1.0005-1);
  assert.equal(row.horizons[2].mean,null);
});

test("breakout requires a close above the previous 20 highs and uses prior turnover only", async () => {
  const { breakoutSignal } = (await import(pathToFileURL(join(output,"backtest/history.js")))).default;
  const prior = Array.from({length:20},()=>({high:110,close:100,volume:12}));
  const today = {high:130,close:120,volume:15};
  assert.equal(breakoutSignal([...prior.slice(1),today]),null);
  assert.equal(breakoutSignal([...prior,{...today,close:110}]),null);
  const signal = breakoutSignal([{high:150,close:150,volume:999},...prior,today]);
  assert.deepEqual(signal,{high:110,multiple:1.5});
  const days = sample.map((d,i)=>({...d,breakouts:i===0 || i===3 ?
    [{ticker:"A",...signal},{ticker:"B",multiple:1.499}] : []}));
  const result = simulate(days,"breakout",1,5);
  assert.equal(result.trades.length,1);
  assert.deepEqual(result.trades[0].picks,["A"]);
  near(result.total,0.8*0.9995/1.0005-1);
});

test("partial allocation keeps cash uninvested and charges only invested capital", async ()=>{
  const {simulatePicks} = (await import(pathToFileURL(join(output,"backtest/engine.js")))).default;
  const run = weight=>simulatePicks(sample.slice(0,2),"partial",1,5,()=>["A"],weight);
  near(run(0.8).total,run(1).total*0.8);
  near(run(0.8).costs,run(1).costs*0.8);
  near(run(0.8).mdd,run(1).mdd*0.8);
  assert.throws(()=>run(1.1));
});

test("breadth uses available ETFs at signal close, then buys only 3% losers at next open", async ()=>{
  const {dayStudy} = (await import(pathToFileURL(join(output,"backtest/day-study.js")))).default;
  const data = fixture();
  data.series.forEach(({bars},i)=>{
    [100, i===0?97:i<19?99:101, i===0?110:90].forEach((close,j)=>{
      Object.assign(bars[198+j],{open:100,close,high:Math.max(close,100),low:Math.min(close,100)});
    });
  });
  const run = ()=>dayStudy(buildHistory(data).slice(0,201),data.series,0)
    .find(r=>r.label==="70% 동반 하락 · 3% 이상 하락 종목 · 투자 100%");
  near(run().total,0.1);
  data.series[18].bars[199].close=100;
  assert.equal(run().count,0);
});
