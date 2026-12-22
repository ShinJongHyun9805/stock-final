import assert from "node:assert/strict";
import { test } from "node:test";
import { detectTops, nextWeekday, projectFive, sma, stageOf } from "../src/entities/dashboard/lesson5.ts";

test("provisional second peak moves before the first decline and strict break", () => {
  const series = [96,100,97,95,98,99,98,97,95,94];
  const stages = series.map((_, i) => {
    const top = detectTops(series.slice(0, i + 1))[0];
    return top ? stageOf(top) : null;
  });
  assert.deepEqual(stages, [null,null,null,null,"형성 중","후보","경계","경계","경계","완성"]);
  assert.deepEqual(detectTops(series)[0], {first:1,valley:3,second:5,forming:4,candidate:5,warning:6,completed:9});
});
test("rebound above second top cancels, flat and unmatched peaks are ignored", () => {
  assert.equal(detectTops([95,100,94,99,98,101,91])[0].invalidated, 5);
  assert.deepEqual(detectTops([98,100,99.9,100,99,130,96]), []);
});
test("a gap can complete a pattern on the first decline", () => {
  assert.equal(detectTops([98,100,94,99,92])[0].completed,4);
});
test("only the oldest of the last five closes sets the next SMA direction", () => {
  const closes = [8400,10000,10200,10400,10300,10500];
  for (const [price, direction] of [[9999,"하락"],[10000,"수평"],[10001,"상승"]]) {
    const result = projectFive(closes,price);
    assert.equal(result.threshold,10000);
    assert.equal(result.direction,direction);
    assert.equal(result.current,sma(closes,5).at(-1));
    assert.equal(result.next,sma([...closes,price],5).at(-1));
  }
  assert.equal(projectFive([1,2,3,4],5),null);
});
test("all averages wait for a full window and skip weekends for projection", () => {
  for (const p of [5,20,60]) {
    const line = sma(Array.from({length:60},(_,i)=>i+1),p);
    assert.ok(Number.isNaN(line[p-2]));
    assert.equal(line[p-1],(p+1)/2);
  }
  assert.equal(nextWeekday("2026-12-22"),"2026-12-23");
  assert.equal(nextWeekday("2026-12-18"),"2026-12-21");
});

// Daily prices in KRW. Replay prefixes so later highs cannot trigger early signals.
test("Hyundai Motor 2026: candle warning precedes the 5-day average turn", () => {
  const dates = [513,514,515,518,519,520,521,522,526,527,528,529,601,602,604,605,608,609,610,611];
  const high = [710000,730000,774500,697000,661000,605000,672000,667000,694000,693000,714000,739000,783000,772000];
  const low = [642000,692000,678000,638000,596000,570000,607000,642000,667000,666000,651000,701000,711000,697000];
  const close = [710000,712000,700000,663000,604000,592000,666000,655000,689000,681000,677000,723000,750000,729000,700000,700000,639000,639000,602000,597000];
  const bars = low.map((low,i) => ({low,close:close[i]}));
  const replay = day => detectTops(high.slice(0,dates.indexOf(day)+1),bars).at(-1);
  assert.equal(stageOf(replay(528)), "형성 중");
  assert.equal(stageOf(replay(529)), "후보");
  assert.equal(dates[replay(529).second], 529);
  const t = replay(602);
  assert.deepEqual([t.first,t.valley,t.second,t.warning].map(i=>dates[i]),[515,520,601,602]);
  const ma = detectTops(sma([646000,646000,...close],5)).at(-1);
  assert.deepEqual([ma.first,ma.valley,ma.second,ma.warning,ma.completed].map(i=>dates[i-2]),[518,522,605,608,611]);
});
test("Samsung Electronics 2026: a lower right peak can warn before the break", () => {
  const dates = [1028,1029,1030,1102,1103,1104,1105,1106,1109,1110,1111,1112,1113,1116,1117,1118,1119,1120];
  const line = [222300,225500,226900,230200,229600,224900,219100,213700,205100,200160,197460,198460,201560,203160,201660,199340,197520,191900];
  const replay = day => detectTops(line.slice(0,dates.indexOf(day)+1)).at(-1);
  assert.equal(stageOf(replay(1116)), "후보");
  assert.equal(stageOf(replay(1117)), "경계");
  const t = replay(1120);
  assert.deepEqual([t.first,t.valley,t.second,t.completed].map(i=>dates[i]),[1102,1111,1116,1120]);
});
test("wick through a candle valley waits for a close, and a higher high clears the warning", () => {
  const highs = [90,100,90,99,96,101];
  const bars = [85,96,80,90,76,92].map((low,i)=>({low,close:highs[i]-4}));
  assert.equal(stageOf(detectTops(highs.slice(0,5), bars)[0]),"경계");
  assert.equal(stageOf(detectTops(highs, bars)[0]),"경계 해제");
  bars[4].close = 79;
  assert.equal(stageOf(detectTops(highs, bars)[0]),"완성");
});
