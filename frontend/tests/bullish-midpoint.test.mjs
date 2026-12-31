import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { after, test } from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";

const output = mkdtempSync(join(tmpdir(), "stock-midpoint-"));
after(() => rmSync(output, { recursive: true, force: true }));
execFileSync(process.execPath, [
  fileURLToPath(import.meta.resolve("typescript/bin/tsc")), "--target", "ES2023", "--module", "commonjs",
  "--strict", "--skipLibCheck", "--outDir", output,
  fileURLToPath(new URL("../src/entities/dashboard/bullishMidpoint.ts", import.meta.url)),
]);
const { bullishMidpoint } = (await import(pathToFileURL(join(output, "bullishMidpoint.js")))).default;
const history = Array.from({ length: 20 }, (_, time) => ({ time, open: 101, high: 102, low: 99, close: 100 }));
const origin = { time: 20, open: 100, high: 111, low: 99, close: 110 };
const next = { time: 21, open: 108, high: 109, low: 106, close: 107 };
const series = [...history, origin, next];
const analyze = (...more) => bullishMidpoint([...series, ...more], Infinity);

test("only completed long bodies with a strictly higher next open qualify", () => {
  assert.equal(bullishMidpoint(series, 19), undefined);
  assert.equal(bullishMidpoint(series.slice(1), Infinity), undefined);
  assert.equal(bullishMidpoint(series.slice(0,-1), Infinity), undefined);
  for (const open of [104,105]) {
    assert.equal(bullishMidpoint([...history, origin, { ...next, open, low: 104 }], Infinity), undefined);
  }
  for (const change of [{high: 120}, {close: 99}, {close: 101.9, high: 102, low: 100}]) {
    assert.equal(bullishMidpoint([...history, {...origin, ...change}, next], Infinity), undefined);
  }
  assert.equal(bullishMidpoint([...history, {...origin, close: 102, high: 102}, next], Infinity).price, 101);
  assert.deepEqual(analyze(), { index: 20, time: 20, price: 105, nextOpen: 108 });
});

test("a touch or lower wick needs a completed close at or above the midpoint", () => {
  for (const low of [105, 103]) {
    const sample = [...history, origin, { ...next, low, close: 105 }];
    assert.equal(bullishMidpoint(sample, 21).defendedAt, 21);
    const live = bullishMidpoint(sample, 20);
    assert.equal(live.pending, "recovered");
    assert.equal(live.defendedAt, undefined);
  }
});

test("live breach leaves prior defense intact, closed breach retires even on later recovery", () => {
  const touch = { ...next, time: 22, low: 105 };
  const breach = { ...next, time: 23, low: 103, close: 104 };
  const live = bullishMidpoint([...series, touch, breach], 22);
  assert.equal(live.defendedAt, 22);
  assert.equal(live.pending, "below");
  assert.equal(live.brokenAt, undefined);
  assert.equal(analyze(touch, breach, { ...next, time: 24 }).brokenAt, 23);
});

test("newest active line takes priority until broken, old origins expire", () => {
  const second = { ...origin, time: 22, open: 107, close: 117, low: 106, high: 118 };
  const follow = { ...next, time: 23, open: 115, high: 116, low: 113, close: 114 };
  assert.equal(analyze(second, follow).price, 112);
  assert.equal(analyze(second, follow, { ...next, time: 24 }).price, 105);
  assert.equal(analyze(...Array.from({length: 59}, (_, i) => ({...next, time: 22+i}))), undefined);
});
