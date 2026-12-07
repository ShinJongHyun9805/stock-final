import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { after, test } from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";

const output = mkdtempSync(join(tmpdir(), "stock-fibonacci-"));
after(() => rmSync(output, { recursive: true, force: true }));
execFileSync(process.execPath, [
  fileURLToPath(import.meta.resolve("typescript/bin/tsc")), "--target", "ES2023", "--module", "commonjs",
  "--strict", "--skipLibCheck", "--outDir", output,
  fileURLToPath(new URL("../src/entities/dashboard/fibonacci.ts", import.meta.url)),
  fileURLToPath(new URL("../src/entities/dashboard/fibonacciAnchors.ts", import.meta.url)),
]);
const { selectFibonacciPivots, fibonacciLevels } = (await import(pathToFileURL(join(output, "fibonacci.js")))).default;
const bars = Array.from({ length: 42 }, (_, time) => {
  let close = 105;
  if (time >= 16) close = 120 - (time - 16) * 3;
  if (time >= 24) close = 96 + (time - 24) * 2;
  if (time >= 32) close = 112 - (time - 32);
  return { time, close, high: close + 1, low: close - 1 };
});

test("both waves share B and use candle extremes; a live rightmost bar cannot confirm C", () => {
  const sample = bars.slice(0, 36);
  const live = selectFibonacciPivots(sample, 34);
  assert.deepEqual([live.peak.value, live.bottom.value, live.rebound.value], [121, 95, 113]);
  assert.equal(live.bottom.confirmedAt.index, 27);
  assert.equal(live.rebound.confirmedAt, null);
  assert.equal(selectFibonacciPivots(sample, 35).rebound.confirmedAt.index, 35);
  assert.equal(selectFibonacciPivots(bars.slice(0, 27), 26).bottom, undefined);
});

test("live highs update the provisional C and an open bar breaching B withdraws it", () => {
  const sample = bars.slice(0, 33);
  const last = sample.pop();
  const update = change => selectFibonacciPivots([...sample, { ...last, ...change }], 31).rebound;
  assert.equal(update({ high: 125 }).value, 125);
  assert.equal(update({ high: 125 }).confirmedAt, null);
  assert.equal(update({ low: 92 }), undefined);
});

test("the newest confirmed three-bar low becomes B even if a previous B was lower", () => {
  const sample = bars.slice(0, 40);
  sample[36] = { ...sample[36], low: 103 };
  assert.equal(selectFibonacciPivots(sample, 38).bottom.index, 24);
  const { peak, bottom } = selectFibonacciPivots(sample, 39);
  assert.equal(bottom.index, 36);
  assert.equal(bottom.confirmedAt.index, 39);
  assert.equal(peak.index, 32);
});

test("a rebound clearing the local A expands to the nearest decline with room at 0.618", () => {
  const sample = Array.from({ length: 32 }, (_, time) => ({ time, high: 175, low: 170, close: 172 }));
  for (const [index, high] of [[5, 400], [12, 330], [19, 250], [24, 210]]) sample[index].high = high;
  sample[27].low = 150;
  function anchors(high) {
    const current = [...sample, { time: 32, high, low: 170, close: high }];
    return selectFibonacciPivots(current, 31);
  }
  assert.equal(anchors(210).peak.index, 24);
  assert.equal(anchors(240).peak.index, 12);
  assert.equal(anchors(350).peak.index, 5); // Above C but already beyond the 0.618 level.
  assert.equal(anchors(450).peak.index, 5); // All loaded peaks have been surpassed.
});

test("a higher provisional C replaces the earlier high and equal highs confirm from the last touch", () => {
  const sample = bars.slice(0, 36);
  for (const high of [125, 125, 122, 121, 120]) {
    sample.push({ time: sample.length, low: 105, close: 110, high });
  }
  for (const lastClosed of [37, 39, 40]) {
    const { rebound } = selectFibonacciPivots(sample.slice(0, lastClosed + 1), lastClosed);
    assert.equal(rebound.index, 37);
    assert.equal(rebound.confirmedAt?.index ?? null, lastClosed === 40 ? 40 : null);
  }
});

test("a small wave can have a confirmed bottom without qualifying Fibonacci legs", () => {
  assert.equal(selectFibonacciPivots([], Infinity).bottom, undefined);
  const noisy = bars.map(({ time, close }) => ({ time, high: close + 20, low: close - 20, close }));
  const { peak, bottom, rebound } = selectFibonacciPivots(noisy, Infinity);
  assert.equal(bottom.index, 24);
  assert.equal(peak, undefined);
  assert.equal(rebound, undefined);
});

test("Toss levels put zero at the second click and project past the first in either direction", () => {
  for (const [start, end, extension] of [[216000, 166000, 246900], [166000, 216000, 135100]]) {
    const levels = fibonacciLevels(start, end);
    assert.deepEqual(levels.map(level => level.ratio), [0, 0.236, 0.382, 0.5, 0.618, 0.786, 1, 1.618]);
    assert.equal(levels[0].price, end);
    assert.equal(levels.find(level => level.ratio === 1).price, start);
    assert.equal(levels.find(level => level.ratio === 1.618).price, extension);
  }
});

const { moveFibonacciAnchor, parseManualAnchors, locateManualAnchors } =
  (await import(pathToFileURL(join(output, "fibonacciAnchors.js")))).default;

test("moving B preserves its companion anchors, snaps to the low and recalculates both waves", () => {
  const original = selectFibonacciPivots(bars, Infinity);
  const { points, error } = moveFibonacciAnchor(original, "bottom", bars[25]);
  assert.equal(error, undefined);
  assert.equal(points.bottom.value, bars[25].low);
  assert.equal(original.bottom.index, 24);
  assert.deepEqual(points.peak, { time: 16, value: 121 });
  assert.deepEqual(points.rebound, { time: 32, value: 113 });
  const loaded = parseManualAnchors(JSON.stringify(points));
  const shifted = locateManualAnchors(loaded, bars.slice(20));
  assert.equal(shifted.bottom.index, 5);
  assert.equal(shifted.peak, undefined);
  assert.equal(fibonacciLevels(loaded.peak.value, loaded.bottom.value).find(level => level.ratio === 0.5).price, 109);
  assert.equal(fibonacciLevels(loaded.bottom.value, loaded.rebound.value).find(level => level.ratio === 0.5).price, 105);
});

test("invalid dates or inverted waves cannot be committed; a missing C can be picked manually", () => {
  const original = selectFibonacciPivots(bars, Infinity);
  assert.ok(moveFibonacciAnchor(original, "bottom", bars[33]).error);
  assert.ok(moveFibonacciAnchor(original, "rebound", { ...bars[33], high: 90 }).error);
  assert.throws(() => parseManualAnchors('{"bottom":{"time":2,"value":null}}'));
  const { points, error } = moveFibonacciAnchor({ bottom: original.bottom }, "rebound", bars[32]);
  assert.equal(error, undefined);
  assert.deepEqual(points.rebound, { time: 32, value: bars[32].high });
});
