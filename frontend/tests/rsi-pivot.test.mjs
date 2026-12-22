import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { test, after } from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import { PATTERN, wilderFixture } from "./rsi-pivot-fixture.mjs";

const output = mkdtempSync(join(tmpdir(), "stock-rsi-test-"));
after(() => rmSync(output, { recursive: true, force: true }));
execFileSync(process.execPath, [
  fileURLToPath(import.meta.resolve("typescript/bin/tsc")),
  "--target", "ES2022", "--module", "commonjs", "--strict", "--skipLibCheck", "--outDir", output,
  resolve(dirname(fileURLToPath(import.meta.url)), "../src/entities/dashboard/rsi-pivot/screener.ts"),
], { stdio: "inherit" });
const { analyzeRsiPivots, toAnalysisBars, calculateWilderRsi } = (await import(pathToFileURL(join(output, "rsi-pivot/analyze.js")))).default;
const { RSI_PIVOT_SETTINGS, DASHBOARD_RSI_SETTINGS } = (await import(pathToFileURL(join(output, "rsi-pivot/model.js")))).default;
const { scanRsiMarkets } = (await import(pathToFileURL(join(output, "rsi-pivot/screener.js")))).default;

const DAY = 86_400_000;
const FROM = Date.parse("2026-06-01");

function fixture(rsi, options = {}) {
  const { lows = { 8: 100, 15: 90 }, highs = {}, closes = {}, lastFinalized = rsi.length - 1, settings = RSI_PIVOT_SETTINGS } = options;
  const bars = rsi.map((_, index) => ({
    time: FROM + DAY * index,
    close: closes[index] ?? 135,
    high: highs[index] ?? 140,
    low: lows[index] ?? 120,
  }));
  return analyzeRsiPivots({ symbol: "TEST", bars, rsi, completedThrough: FROM + DAY * lastFinalized }, settings);
}

test("3+3 pivot dates and descending resistance are computed when H2 actually confirms", () => {
  assert.equal(fixture(PATTERN.slice(0, 14)).resistance, null);
  const open = fixture(PATTERN.slice(0, 15), { lastFinalized: 13 });
  assert.deepEqual(open.rsiPivots.candidates.filter(({ kind }) => kind === "high").map(({ index }) => index), [11]);
  assert.equal(open.resistance, null);

  const result = fixture(PATTERN.slice(0, 15));
  assert.equal(result.state, "TWO_TOUCH");
  assert.equal(result.resistance.start.index, 3);
  assert.equal(result.resistance.end.index, 11);
  assert.equal(result.resistance.slope, -1);
  assert.equal(result.resistance.intercept, 73);
  assert.deepEqual(result.resistance.formedAt, { index: 14, time: FROM + 14 * DAY });
  assert.equal(result.resistanceValue, 59);
});

test("rising highs are excluded, as are resistance pairs breached during formation", () => {
  const rising = PATTERN.slice(0, 15);
  rising[11] = 75;
  assert.equal(fixture(rising).resistance, null);
  const breached = PATTERN.slice(0, 15);
  breached[13] = 61.5;
  assert.equal(fixture(breached).resistance, null);
});

test("the third approach requires the exact band, an increasing RSI and a narrowing gap", () => {
  const result = fixture(PATTERN.slice(0, 18), { lastFinalized: 16 });
  assert.equal(result.state, "APPROACHING_THIRD_TOUCH");
  assert.equal(result.distance, 3);
  assert.equal(result.resistance.touches.length, 2);
  assert.equal(result.barFinalized, false);
  const tooFar = [...PATTERN.slice(0, 17), 52.9];
  assert.equal(fixture(tooFar).state, "TWO_TOUCH");
  const falling = [...PATTERN.slice(0, 16), 54, 53.5];
  assert.equal(fixture(falling).state, "TWO_TOUCH");
});

test("consecutive nearby bars remain one touch, contact is visible live, and H3 confirms only after three closed neighbors", () => {
  const live = fixture(PATTERN.slice(0, 19), { lastFinalized: 17 });
  assert.equal(live.state, "THIRD_TOUCH_CONTACT");
  assert.equal(live.resistance.touches[2].index, 18);
  const consecutive = fixture(PATTERN.slice(0, 20));
  assert.equal(consecutive.resistance.touches.length, 3);
  assert.equal(consecutive.resistance.touches[2].lastIndex, 19);
  const rejected = fixture(PATTERN.slice(0, 21));
  assert.equal(rejected.state, "THIRD_TOUCH_REJECTED");
  assert.equal(rejected.resistance.touches[2].pivot, null);

  assert.equal(fixture(PATTERN.slice(0, 22), { lastFinalized: 20 }).state, "THIRD_TOUCH_REJECTED");
  const confirmed = fixture(PATTERN.slice(0, 22));
  assert.equal(confirmed.state, "THIRD_TOUCH_CONFIRMED");
  assert.equal(confirmed.resistance.touches[2].pivot.confirmedAt.index, 21);
});

test("an early brush of the zone does not start a touch that can count later", () => {
  const brushed = [...PATTERN.slice(0, 14), 58.5, 57.9, 56.6, 55.8];
  const result = fixture(brushed);
  assert.equal(result.state, "TWO_TOUCH");
  assert.equal(result.resistance.touches.length, 2);
});

test("breakout is recognized without H3, retracted if the live bar fails, and archived once confirmed", () => {
  const breakout = [...PATTERN.slice(0, 17), 57];
  assert.equal(fixture(breakout, { lastFinalized: 16 }).state, "BREAKOUT_CANDIDATE");
  assert.equal(fixture([...breakout.slice(0, -1), 52], { lastFinalized: 16 }).state, "TWO_TOUCH");

  const result = fixture(breakout);
  assert.equal(result.state, "BREAKOUT_CONFIRMED");
  assert.equal(result.resistance, null);
  assert.equal(result.archivedResistance[0].touches.length, 2);
  assert.equal(result.archivedResistance[0].breakoutAt.index, 17);
  const after = fixture([...breakout, 53, 54, 56, 56.5]);
  assert.ok(!after.resistance || after.resistance.end.index !== 11);
  assert.equal(after.archivedResistance[0].endedAt.index, 17);
  assert.notEqual(after.state, "APPROACHING_THIRD_TOUCH");
});

test("five-minute close prices produce intraday pivots and only a closed bar confirms the break", () => {
  const start = Date.parse("2026-12-03T00:00:00Z");
  const duration = 5 * 60_000;
  function analyze(lastRsi, closed) {
    const candles = wilderFixture([...PATTERN.slice(0, 17), lastRsi]).map((candle, i) => ({
      ...candle, tradeDate: new Date(start + i * duration).toISOString(),
    }));
    const bars = toAnalysisBars(candles);
    return analyzeRsiPivots({ symbol: "TEST", timeframe: "5", bars, completedThrough: bars.at(closed ? -1 : -2).time });
  }
  const live = analyze(57, false);
  assert.equal(live.timeframe, "5");
  assert.ok(Math.abs(live.currentRsi - 57) < 1e-8);
  assert.equal(live.resistance.end.time - live.resistance.start.time, 8 * duration);
  assert.equal(live.state, "BREAKOUT_CANDIDATE");
  assert.equal(analyze(52, false).state, "TWO_TOUCH");
  assert.equal(analyze(57, true).state, "BREAKOUT_CONFIRMED");
});

test("an optional closed-bar follow-through is supported and crossing from already above does not count", () => {
  const breakout = [...PATTERN.slice(0, 17), 57];
  const settings = { ...RSI_PIVOT_SETTINGS, breakoutConfirmationBars: 1 };
  assert.equal(fixture(breakout, { settings }).state, "BREAKOUT_CANDIDATE");
  assert.equal(fixture([...breakout, 56.3], { settings }).state, "BREAKOUT_CONFIRMED");
  assert.notEqual(fixture([...breakout, 54], { settings }).state, "BREAKOUT_CONFIRMED");

  const invalidated = fixture([...PATTERN.slice(0, 17), 56.3, 57]);
  assert.equal(invalidated.state, "INVALIDATED");
  assert.equal(invalidated.resistance, null);
  assert.equal(invalidated.archivedResistance.length, 1);
});

test("a support touch, rebound, break and recovery can refer to the same ascending line", () => {
  const values = [...PATTERN.slice(0, 18), 50, 49, 48, 45.1, 48, 44, 45.5, 49.5];
  const touch = fixture(values.slice(0, 22), { lastFinalized: 20 }).supportFollowUp;
  assert.equal(touch.state, "TOUCH");
  assert.equal(touch.finalized, false);
  assert.equal(touch.event.index, 21);
  assert.equal(fixture(values.slice(0, 23), { lastFinalized: 21 }).supportFollowUp.state, "TOUCH");

  const rebound = fixture(values.slice(0, 23)).supportFollowUp;
  assert.equal(rebound.state, "REBOUNDED");
  assert.equal(rebound.event.index, 22);
  assert.equal(fixture(values.slice(0, 24), { lastFinalized: 22 }).supportFollowUp.state, "REBOUNDED");
  const broken = fixture(values.slice(0, 24)).supportFollowUp;
  assert.equal(broken.state, "BROKEN");
  assert.equal(broken.event.index, 23);
  assert.equal(fixture(values, { lastFinalized: 24 }).supportFollowUp.state, "BROKEN");
  const recovered = fixture(values).supportFollowUp;
  assert.equal(recovered.state, "RECOVERED");
  assert.equal(recovered.event.index, 25);
  for (const { line } of [touch, rebound, broken, recovered]) {
    assert.deepEqual([line.start.index, line.end.index], [7, 14]);
  }
});

test("the breakout peak excludes the trigger bar and keeps updating after RSI tracking stops", () => {
  const values = [...PATTERN.slice(0, 17), 57, 57, 56, 50, 60];
  const prices = { closes: { 17: 135 }, highs: { 17: 180, 18: 148, 19: 153, 20: 160, 21: 200 } };
  assert.equal(fixture(values.slice(0, 18), { ...prices, lastFinalized: 16 }).breakoutFollowUp, null);
  const confirmation = fixture(values.slice(0, 18), prices).breakoutFollowUp;
  assert.equal(confirmation.state, "WAITING");
  assert.equal(confirmation.confirmationClose, 135);
  assert.equal(confirmation.pricePeak, null);

  const open = fixture(values.slice(0, 19), { ...prices, lastFinalized: 17 }).breakoutFollowUp;
  assert.equal(open.state, "WAITING");
  assert.equal(open.pricePeak.value, 148);
  assert.equal(open.pricePeak.finalized, false);
  const holding = fixture(values.slice(0, 21), { ...prices, lastFinalized: 19 }).breakoutFollowUp;
  assert.equal(holding.state, "HOLDING");
  assert.equal(holding.pricePeak.value, 160);
  assert.equal(holding.pricePeak.finalized, false);

  const failure = fixture(values, { ...prices, lastFinalized: 20 }).breakoutFollowUp;
  assert.equal(failure.state, "FAILED");
  assert.equal(failure.event.index, 20);
  assert.equal(failure.through.index, 20);
  assert.deepEqual(failure.pricePeak, { index: 21, time: FROM + 21 * DAY, value: 200, finalized: false });
  assert.equal(fixture(values, prices).breakoutFollowUp.pricePeak.finalized, true);

  const ended = fixture([...values.slice(0, 19), null, 60, 62], prices).breakoutFollowUp;
  assert.equal(ended.state, "ENDED");
  assert.equal(ended.through.index, 18);
  assert.equal(ended.pricePeak.value, 200);
});

test("breakout comparison uses the breakout day's smoothed 5-bar %K, including provisional values", () => {
  const values = [...PATTERN.slice(0, 17), 57];
  const prices = { lows: {}, closes: { 14: 128, 15: 126, 16: 130, 17: 138 } };
  const live = fixture(values, { ...prices, lastFinalized: 16 }).breakoutStochastic;
  assert.equal(live.finalized, false);
  assert.equal(live.previous, 40);
  assert.equal(live.value, (30 + 50 + 90) / 3);
  const later = fixture([...values, 53, 52], prices).breakoutStochastic;
  assert.deepEqual(later, { ...live, finalized: true });
});

test("higher RSI lows make a support line and lower paired price lows make an independent divergence", () => {
  const result = fixture(PATTERN.slice(0, 19));
  assert.equal(result.divergence.bullish, true);
  const { first, second, confirmedAt } = result.divergence.confirmed;
  assert.deepEqual([first.rsi.index, first.price.index, second.rsi.index, second.price.index], [7, 8, 14, 15]);
  assert.equal(result.divergence.confirmed.rsiRise, 5);
  assert.equal(result.divergence.confirmed.priceDrop, 0.1);
  assert.equal(confirmedAt.index, 18);
  assert.ok(result.support.slope > 0);
});

test("a second low can draw as a candidate early and must wait for both sides, without gating on H3", () => {
  const early = fixture(PATTERN.slice(0, 16), { lastFinalized: 14 });
  assert.equal(early.state, "TWO_TOUCH");
  assert.equal(early.divergence.bullish, false);
  assert.equal(early.divergence.candidate.second.price.index, 15);
  assert.equal(early.divergence.candidate.confirmedAt, null);
  const unclosedRightBar = fixture(PATTERN.slice(0, 19), { lastFinalized: 17 });
  assert.equal(unclosedRightBar.divergence.confirmed, null);
  assert.ok(unclosedRightBar.divergence.candidate);
  assert.ok(fixture(PATTERN.slice(0, 19)).divergence.confirmed);
});

test("higher price lows, unmatched dates, insufficient thresholds and new lower lows do not emit a confirmed divergence", () => {
  const rsi = PATTERN.slice(0, 19);
  for (const lows of [{ 8: 90, 15: 100 }, { 8: 100, 18: 90 }, { 8: 100, 15: 99.51 }]) {
    assert.equal(fixture(rsi, { lows }).divergence.confirmed, null);
  }
  assert.ok(fixture(rsi, { lows: { 8: 100, 15: 99.5 } }).divergence.confirmed);

  const lowRsiRise = rsi.slice();
  lowRsiRise[14] = 36.9;
  assert.equal(fixture(lowRsiRise).divergence.confirmed, null);
  const low = { 8: 100, 15: 90, 20: 88 };
  assert.equal(fixture(PATTERN.slice(0, 21), { lows: low }).divergence.confirmed, null);
  assert.ok(fixture(PATTERN.slice(0, 21), { lows: low, lastFinalized: 19 }).divergence.confirmed);
  const ttl = { ...RSI_PIVOT_SETTINGS, divergenceValidBars: 2 };
  assert.equal(fixture(PATTERN.slice(0, 21), { settings: ttl }).divergence.confirmed, null);
});

test("a later, closer price pivot cannot reassign a low pair already confirmed", () => {
  const rsi = [58, 56, 55, 50, 44, 36, 31, 37, 45, 50, 55, 56, 55, 49, 46, 43, 40, 37, 48, 51, 53, 55, 57, 60];
  const lows = { 6: 105, 14: 90, 19: 97 };
  const before = fixture(rsi.slice(0, 21), { lows });
  const after = fixture(rsi, { lows });
  assert.equal(before.divergence.confirmed.second.price.index, 14);
  assert.deepEqual(after.divergence.confirmed, before.divergence.confirmed);
});

test("sparse series and empty history fail safely, and Wilder RSI uses a fresh seed after a gap", () => {
  assert.equal(fixture([]).currentRsi, null);
  const missing = PATTERN.slice(0, 16);
  missing[8] = null;
  assert.equal(fixture(missing).resistance, null);
  const bars = toAnalysisBars(wilderFixture(PATTERN));
  const actual = calculateWilderRsi(bars, 14);
  assert.ok(actual.slice(0, 14).every((value) => value === null));
  PATTERN.forEach((value, index) => assert.ok(Math.abs(value - actual[index + 15]) < 1e-8));
  bars[15].close = NaN;
  assert.ok(calculateWilderRsi(bars, 14).slice(15, 30).every((value) => value === null));
});

test("every confirmed pivot is available in the as-of prefix at its confirmation, even when the display window shifts", () => {
  const input = [...PATTERN, ...PATTERN, ...PATTERN, ...PATTERN, ...PATTERN, ...PATTERN];
  const full = fixture(input);
  const byConfirmation = new Map();
  for (const pivot of full.rsiPivots.confirmed) {
    const { index } = pivot.confirmedAt;
    if (!byConfirmation.has(index)) byConfirmation.set(index, fixture(input.slice(0, index + 1)));
    assert.deepEqual(byConfirmation.get(index).rsiPivots.confirmed.find((item) => item.index === pivot.index && item.kind === pivot.kind), pivot);
  }
  assert.deepEqual(fixture(input), full);
});

test("screening prioritizes confirmed divergence plus approaching H3 and handles insufficient candles", () => {
  const priority = { symbol: "PRIORITY", candles: wilderFixture([...PATTERN.slice(0, 18), 53.5]) };
  const contact = { symbol: "CONTACT", candles: wilderFixture(PATTERN.slice(0, 19)) };
  const empty = { symbol: "EMPTY", candles: [] };
  const result = scanRsiMarkets([contact, priority, empty]);
  assert.equal(result.count, 3);
  assert.equal(result.insufficient, 1);
  assert.deepEqual(result.matches.map(({ symbol }) => symbol), ["PRIORITY", "CONTACT"]);
  assert.equal(result.matches[0].priority, 1);
  assert.equal(result.matches[0].state, "APPROACHING_THIRD_TOUCH");
  assert.equal(result.matches[0].divergence, "confirmed");
});

const BEARISH_HIGHS = { 4: 200, 12: 201 };
const SUPPORT_BREAK = [...PATTERN.slice(0, 18), 50, 49, 48, 45.1, 48, 44, 45.5, 49.5];

test("paired higher price and lower RSI highs confirm only on the later right-hand close", () => {
  const read = (length, options = {}) => fixture(PATTERN.slice(0, length), { highs: BEARISH_HIGHS, ...options }).bearishDivergence;
  const early = read(13, { lastFinalized: 11 });
  assert.equal(early.confirmed, null);
  assert.equal(early.candidate.confirmedAt, null);
  assert.equal(read(16, { lastFinalized: 14 }).candidate.second.price.index, 12);
  const { confirmed, candidate } = read(16);
  assert.equal(candidate, null);
  assert.deepEqual([confirmed.first.price.index, confirmed.first.rsi.index, confirmed.second.price.index, confirmed.second.rsi.index], [4, 3, 12, 11]);
  assert.equal(confirmed.confirmedAt.index, 15);

  for (const highs of [{ 4: 200, 12: 200.99 }, { 4: 200, 12: 198 }, { 4: 200, 15: 205 }]) {
    assert.equal(read(19, { highs }).confirmed, null);
  }
  const atThreshold = PATTERN.slice(0, 16);
  atThreshold[11] = 68;
  assert.ok(fixture(atThreshold, { highs: BEARISH_HIGHS }).bearishDivergence.confirmed);
  atThreshold[11] = 68.1;
  assert.equal(fixture(atThreshold, { highs: BEARISH_HIGHS }).bearishDivergence.confirmed, null);
});

test("a higher intraday high invalidates the bearish signal on close, and an equal high preserves it", () => {
  const read = (high, lastFinalized) => fixture(PATTERN.slice(0, 18), {
    highs: { ...BEARISH_HIGHS, 17: high }, lastFinalized,
  }).bearishDivergence;
  assert.ok(read(202, 16).confirmed);
  assert.ok(read(201, 17).confirmed);
  assert.equal(read(202, 17).confirmed, null);
  assert.deepEqual(read(202, 17).invalidatedAt, { index: 17, time: FROM + DAY * 17, value: 202 });
});

test("support breaks use the bearish signal valid on that close, and realized lows outlive RSI recovery", () => {
  const lows = { 23: 80, 24: 115, 25: 109, 26: 100 };
  const read = (rsi, options = {}) => fixture(rsi, { highs: BEARISH_HIGHS, lows, ...options });
  const open = read(SUPPORT_BREAK.slice(0, 24), { lastFinalized: 22 });
  assert.equal(open.bearishDivergence.supportBreakAt, null);
  assert.equal(open.breakdownFollowUp, null);
  const broken = read(SUPPORT_BREAK.slice(0, 24));
  assert.equal(broken.bearishDivergence.supportBreakAt.index, 23);
  assert.equal(broken.breakdownFollowUp.state, "WAITING");
  assert.equal(broken.breakdownFollowUp.priceLow, null);
  assert.equal(read(SUPPORT_BREAK.slice(0, 25)).breakdownFollowUp.state, "HOLDING");
  assert.equal(read(SUPPORT_BREAK, { lastFinalized: 24 }).breakdownFollowUp.state, "HOLDING");
  const recovered = read([...SUPPORT_BREAK, 50], { lastFinalized: 25 }).breakdownFollowUp;
  assert.equal(recovered.state, "RECOVERED");
  assert.equal(recovered.event.index, 25);
  assert.equal(recovered.confirmationClose, 135);
  assert.deepEqual(recovered.priceLow, { index: 26, time: FROM + DAY * 26, value: 100, finalized: false });
  const ended = read([...SUPPORT_BREAK.slice(0, 24), null, 50, 52]).breakdownFollowUp;
  assert.equal(ended.state, "ENDED");
  assert.equal(ended.priceLow.value, 100);

  const invalidOnBreak = read(SUPPORT_BREAK, { highs: { ...BEARISH_HIGHS, 23: 202 } });
  assert.equal(invalidOnBreak.bearishDivergence.supportBreakAt, null);
  const invalidAfter = read(SUPPORT_BREAK, { highs: { ...BEARISH_HIGHS, 24: 202 } });
  assert.equal(invalidAfter.bearishDivergence.confirmed, null);
  assert.equal(invalidAfter.bearishDivergence.supportBreakAt.index, 23);
});

test("the screener includes a bearish-only market and distinguishes provisional from confirmed highs", () => {
  const values = PATTERN.slice(0, 15);
  const candles = wilderFixture(values).map((bar, index) => ({
    ...bar, low: 800, high: index === 19 ? 1210 : index === 27 ? 1250 : 1150,
  }));
  const { matches } = scanRsiMarkets([
    { symbol: "CANDIDATE", candles: candles.slice(0, -1) },
    { symbol: "CONFIRMED", candles },
  ]);
  assert.deepEqual(matches.map(({ symbol, divergence, bearishDivergence }) =>
    [symbol, divergence, bearishDivergence]), [
    ["CONFIRMED", null, "confirmed"], ["CANDIDATE", null, "candidate"],
  ]);
});

test("chart history keeps both confirmed directions after invalidation and after the current window moves", () => {
  const highs = { ...BEARISH_HIGHS, 20: 210 };
  const lows = { 8: 100, 15: 90, 20: 85 };
  const read = (rsi, options = {}) => fixture(rsi, { highs, lows, ...options });
  const both = read(PATTERN.slice(0, 19));
  const events = both.divergenceHistory;
  assert.deepEqual(events.map(({ first, confirmedAt }) => [first.rsi.kind, confirmedAt.index]), [["high", 15], ["low", 18]]);
  assert.deepEqual(read(PATTERN.slice(0, 19), { lastFinalized: 17 }).divergenceHistory, events.slice(0, 1));
  assert.deepEqual(read(PATTERN.slice(0, 16), { lastFinalized: 14 }).divergenceHistory, []);
  const invalidated = read(PATTERN.slice(0, 21));
  assert.equal(invalidated.divergence.confirmed, null);
  assert.equal(invalidated.bearishDivergence.confirmed, null);
  assert.deepEqual(invalidated.divergenceHistory, events);
  const old = read([...PATTERN, ...Array(125).fill(50)]);
  assert.deepEqual(old.divergenceHistory.slice(0, 2), events);
  assert.deepEqual(old.divergenceHistory, read([...PATTERN, 50, 50, 50]).divergenceHistory);
  assert.equal(old.bearishDivergence.invalidatedAt, null);
  assert.equal(old.divergence.confirmed, null);
  const shortWindow = read(PATTERN, { settings: { ...RSI_PIVOT_SETTINGS, lookback: 8 } });
  assert.deepEqual(shortWindow.divergenceHistory, []);
});

test("the latest divergence summary selects one current event and ignores archived chart signals", async () => {
  const { latestDivergenceStatus } = (await import(pathToFileURL(join(output, "rsi-pivot/divergence.js")))).default;
  const options = { highs: BEARISH_HIGHS };
  const both = fixture(PATTERN.slice(0, 19), options);
  assert.equal(latestDivergenceStatus(both).signal, both.divergence.confirmed);
  const invalidated = fixture(PATTERN.slice(0, 21), { highs: { ...BEARISH_HIGHS, 20: 210 } });
  assert.deepEqual(latestDivergenceStatus(invalidated), { signal: null, bearish: true, time: FROM + 20 * DAY });
  const past = fixture([...PATTERN, ...Array(125).fill(50)], options);
  assert.ok(past.divergenceHistory.length);
  assert.equal(latestDivergenceStatus(past), undefined);
});

test("bearish chart patterns chain shared highs and track the rising intervening lows through a closed break", () => {
  const options = { highs: { ...BEARISH_HIGHS, 19: 205 } };
  const rsi = [...PATTERN.slice(0, 22), 47, 43, 39, 40, 42];
  const read = (length, extra = {}) => fixture(rsi.slice(0, length), { ...options, ...extra }).bearishPatterns;
  assert.equal(read(15).length, 0);
  assert.equal(read(17)[0].support, null);
  assert.equal(read(18)[0].support.end.index, 14);
  const [pattern] = read(rsi.length);
  assert.deepEqual(pattern.highs.map(p => p.rsi.index), [3, 11, 18]);
  assert.equal(pattern.firstLow.index, 7);
  assert.equal(pattern.support.state, "BREAKOUT_CONFIRMED");
  assert.equal(pattern.supportEnd.index, pattern.support.endedAt.index);
  const breakIndex = pattern.supportEnd.index;
  const [live] = read(breakIndex + 1, { lastFinalized: breakIndex - 1 });
  assert.equal(live.support.endedAt, null);
  assert.equal(live.supportEnd.index, breakIndex - 1);
  const fallingLows = [...rsi];
  fallingLows[14] = 30;
  assert.equal(fixture(fallingLows, options).bearishPatterns[0].support, null);
});

test("L3 recovery separates the lowest closed bar from the review signal and waits for close", () => {
  const base = [...PATTERN.slice(0, 18), 50, 49, 48];
  // The rising line is at 45 on bar 21. Bar 22 makes a lower low.
  const values = [...base, 43.5, 43, 46.5, 49];
  const pending = fixture(values, { lastFinalized: 23 }).supportFollowUp;
  assert.equal(pending.state, "BROKEN");
  assert.equal(pending.l3Candidate, undefined);
  const recovered = fixture(values).supportFollowUp;
  assert.equal(recovered.state, "RECOVERED");
  assert.equal(recovered.event.index, 24);
  assert.deepEqual(recovered.l3Candidate, { index: 22, time: FROM + 22 * DAY, value: 43 });
  const touched = fixture([...base, 45, 44, 48]).supportFollowUp;
  assert.equal(touched.l3Candidate.index, 22);
  assert.equal(touched.event.index, 23);
});

test("deep, late and subsequent support recoveries do not count as L3", () => {
  const base = [...PATTERN.slice(0, 18), 50, 49, 48];
  for (const tail of [[41.9, 48], [44, 44, 46, 47, 50], [45.1, 48, 44, 45.5, 49.5], [43, 48, 43, 50]]) {
    const result = fixture([...base, ...tail]).supportFollowUp;
    assert.equal(result.state, "RECOVERED");
    assert.equal(result.l3Candidate, undefined);
  }
});

test("a new support anchored on the third low does not hide recovery on its confirmation close", () => {
  const values = [...PATTERN.slice(0, 18), 50, 49, 48, 43.5, 44, 46, 49];
  const result = fixture(values);
  assert.equal(result.support.end.index, 21);
  assert.equal(result.supportFollowUp.l3Candidate.index, 21);
  assert.equal(result.supportFollowUp.event.index, 24);
  assert.equal(fixture([...values, 51]).supportFollowUp.event.index, 24);
});

test("blue L1–L2 support extends through recovery and retains the first signal", () => {
  const base = [...PATTERN.slice(0, 18), 50, 49, 48];
  const read = (tail, lastFinalized) =>
    fixture([...base, ...tail], { highs: BEARISH_HIGHS, lastFinalized }).bearishPatterns[0];
  const values = [43.5, 43, 46.5, 49];
  const current = fixture([...base, ...values, 50], { highs: BEARISH_HIGHS, lastFinalized: 24 });
  assert.equal(current.blueSupportRecovery.event.index, 24);
  assert.equal(fixture([...base, ...values, 50], { highs: BEARISH_HIGHS }).blueSupportRecovery, undefined);
  const pending = read(values, 23);
  assert.equal(pending.support.endedAt.index, 21);
  assert.equal(pending.supportEnd.index, 23);
  assert.equal(pending.recovery, undefined);
  const recovered = read([...values, 50, 40, 53]);
  assert.equal(recovered.supportEnd.index, 24);
  assert.equal(recovered.recovery.l3Candidate.index, 22);
  assert.equal(recovered.recovery.event.index, 24);
  assert.equal(read([41.9, 48]).recovery, undefined);
  const late = read([44, 44, 46, 47, 50]);
  assert.equal(late.supportEnd.index, 24);
  assert.equal(late.recovery, undefined);
  assert.equal(read([45.1, 48, 44, 45.5, 49.5]).recovery, undefined);
});

test("dashboard low confirms only at the second right close, one bar before ETF analysis", () => {
  const values = [65, 60, 50, 30, 40, 45, 55];
  const read = (n, lastFinalized = n - 1) =>
    fixture(values.slice(0, n), { settings: DASHBOARD_RSI_SETTINGS, lastFinalized }).rsiPivots;
  for (const result of [read(4), read(5), read(6, 4)]) {
    assert.equal(result.candidates[0].index, 3);
    assert.equal(result.confirmed.length, 0);
  }
  assert.deepEqual(read(6).confirmed[0].confirmedAt, { index: 5, time: FROM + 5 * DAY });
  assert.equal(fixture(values).rsiPivots.confirmed[0].confirmedAt.index, 6);
});

test("5-bar lows reject ties and lower replacements, keeping five bars between confirmed lows", () => {
  const lows = rsi => fixture(rsi, { settings: DASHBOARD_RSI_SETTINGS }).rsiPivots.confirmed
    .filter(p => p.kind === "low").map(p => p.index);
  assert.deepEqual(lows([50, 45, 30, 40, 30]), []);
  assert.deepEqual(lows([50, 45, 30, 40, 25, 35, 40]), [4]);
  assert.deepEqual(lows([50, 45, 30, 40, 45, 20, 40, 45, 25, 35, 40]), [2, 8]);
});

test("chart and screener agree when the second price low confirms on the fifth bar", () => {
  for (const length of [17, 18]) {
    const candles = wilderFixture(PATTERN.slice(0, length));
    const chart = analyzeRsiPivots({ symbol: "TEST", bars: toAnalysisBars(candles) }, DASHBOARD_RSI_SETTINGS);
    const match = scanRsiMarkets([{ symbol: "TEST", candles }]).matches[0];
    assert.equal(match.divergence, length === 17 ? "candidate" : "confirmed");
    assert.equal(chart.divergence.bullish, match.divergence === "confirmed");
    assert.equal(chart.state, match.state);
  }
});

test("higher RSI low needs no price drop or two-point minimum and waits for both right bars", () => {
  const rsi = [50, 40, 30, 40, 50, 45, 38, 30.5, 36, 40];
  const read = (values, lastFinalized = values.length - 1) =>
    fixture(values, { settings: DASHBOARD_RSI_SETTINGS, lows: { 2: 90, 7: 100 }, lastFinalized });
  const early = read(rsi.slice(0, 8));
  assert.equal(early.higherLow.candidate.first.value, 30);
  assert.equal(early.higherLow.candidate.second.value, 30.5);
  assert.equal(early.divergence.candidate, null);
  assert.equal(read(rsi, 8).higherLow.confirmed, null);
  assert.equal(read(rsi).higherLow.confirmed.second.confirmedAt.index, 9);
  assert.equal(read(rsi).higherLow.candidate, null);
  assert.equal(read(rsi).divergence.confirmed, null);
  assert.equal(read([...rsi.slice(0, 8), 29]).higherLow.candidate, null);
  assert.equal(read(rsi.with(7, 30)).higherLow.confirmed, null);
  assert.equal(read(rsi.with(5, null)).higherLow.confirmed, null);
});

test("higher low and divergence have independent confirmation and invalidation", () => {
  const read = n => fixture(PATTERN.slice(0, n), {
    settings: DASHBOARD_RSI_SETTINGS, lows: { 8: 100, 15: 90, 18: 89 },
  });
  assert.equal(read(17).higherLow.confirmed.second.index, 14);
  assert.equal(read(17).divergence.candidate.second.price.index, 15);
  assert.equal(read(18).divergence.confirmed.confirmedAt.index, 17);
  assert.equal(read(19).divergence.invalidatedAt.index, 18);
  assert.equal(read(19).divergence.confirmed, null);
  assert.equal(read(19).higherLow.confirmed.second.index, 14);
});

const dashboard = (values, options = {}) => fixture(values, { settings: DASHBOARD_RSI_SETTINGS, ...options });

test("replay separates H3 rejection, H4 approach, H4 contact, pivot confirmation and H5", () => {
  const sequence = [...PATTERN, 46, 48, 43, 40, 37, 40, 43, 39, 36];
  const states = [];
  let previous = [];
  for (let end = 24; end <= sequence.length; end++) {
    const result = dashboard(sequence.slice(0, end));
    const line = result.resistance;
    assert.deepEqual([line.start.index, line.end.index], [3, 11]);
    assert.deepEqual(line.events.slice(0, previous.length), previous);
    previous = line.events;
    states.push(result.state);
  }
  assert.deepEqual(states.slice(0, 5), [
    "THIRD_TOUCH_CONFIRMED", "APPROACHING_REPEAT", "REPEAT_CONTACT", "REPEAT_REJECTED", "REPEAT_CONFIRMED",
  ]);
  assert.deepEqual(previous.filter(e => e.kind === "contact").map(e => e.index), [18, 25, 30]);
  assert.deepEqual(previous.filter(e => e.kind === "pivot").map(e => e.index), [20, 27, 32]);
  assert.deepEqual(previous.filter(e => e.kind === "reaction").map(e => e.index), [20, 26, 31]);
  const live = dashboard(sequence.slice(0, 28), { lastFinalized: 26 });
  assert.equal(live.resistance.touches[3].pivot, null);
  assert.equal(live.state, "REPEAT_REJECTED");
  const scanned = scanRsiMarkets([{ symbol: "T", candles: wilderFixture(sequence.slice(0, 26)) }]);
  assert.equal(scanned.matches[0].touches, 4);
  assert.equal(scanned.matches[0].state, "REPEAT_CONTACT");
});

test("repeat visits work in the opposite direction on rising support", () => {
  const sequence = [...PATTERN, 46, 48, 43, 40].map(value => 100 - value);
  const result = dashboard(sequence);
  assert.equal(result.support.touches[3].pivot.index, 25);
  assert.equal(result.supportFollowUp.state, "REBOUNDED");
  assert.equal(result.supportFollowUp.event.index, 26);
});

test("crossing attempts, returns and direct breaks are independent of contact count", () => {
  const firstAttempt = PATTERN.with(18, 54).with(19, 54.1);
  const values = [...firstAttempt, 46, 49];
  const live = dashboard(values, { lastFinalized: 24 }).signalLine;
  assert.equal(live.state, "BREAKOUT_CANDIDATE");
  assert.equal(live.events.at(-1).finalized, false);
  const revised = dashboard([...firstAttempt, 46, 47.8], { lastFinalized: 24 }).resistance;
  assert.equal(revised.attempts, 1);
  assert.equal(revised.touches.length, 4);
  const line = dashboard(values).archivedResistance.find(l => l.start.index === 3 && l.end.index === 11);
  assert.equal(line.touches.length, 3);
  assert.deepEqual(line.events.filter(e => ["attempt", "return", "break"].includes(e.kind))
    .map(e => [e.kind, e.ordinal, e.index]), [
    ["attempt", 1, 19], ["return", 1, 20], ["attempt", 2, 25], ["break", 2, 25],
  ]);
});

test("breakout evidence freezes the price high known before the break and excludes later highs", () => {
  const values = [...PATTERN.slice(0, 17), 57, 58, 59, 60, 61];
  const options = { highs: { 10: 150, 17: 155, 18: 165 }, closes: { 17: 152 } };
  const before = dashboard(values.slice(0, 18), { ...options, lastFinalized: 16 });
  assert.equal(before.breakoutContext.finalized, false);
  assert.equal(before.breakoutContext.priceState, "crossed");
  const later = dashboard(values, options);
  assert.equal(later.breakoutContext.previousHigh.index, 10);
  assert.equal(later.priceContext.previousHigh.index, 18);
  assert.equal(later.priceContext.priceState, "below");
  assert.deepEqual(later.breakoutContext, dashboard(values.slice(0, 18), options).priceContext);
});

test("5,3,3 K measures elapsed bars and reverse steps without assuming a time cutoff", () => {
  const closes = [0,0,0,0,0,0,0,60,90,0,40,100,100];
  const result = dashboard(closes.map(() => 50), {
    highs: closes.map(() => 100), lows: closes.map(() => 0), closes,
  });
  assert.deepEqual(result.priceContext.traversal, {
    direction: "up", start: FROM + DAY * 7, end: FROM + DAY * 12, bars: 5, reversals: 1,
  });
});

test("a new competing line cannot hide the previous leading resistance breaking on the current bar", () => {
  const values = [...PATTERN.with(19, 54.7), 46];
  const prior = dashboard(values).resistance;
  assert.deepEqual([prior.start.index, prior.end.index], [3, 11]);
  for (const lastFinalized of [24, 25]) {
    const result = dashboard([...values, 49], { lastFinalized });
    assert.equal(result.state, lastFinalized === 24 ? "BREAKOUT_CANDIDATE" : "BREAKOUT_CONFIRMED");
    assert.deepEqual([result.signalLine.start.index, result.signalLine.end.index], [3, 11]);
  }
});
