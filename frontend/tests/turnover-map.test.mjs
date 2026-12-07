import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import ts from "typescript";

const source = readFileSync(new URL("../src/entities/barometer/turnover-map.ts", import.meta.url), "utf8");
const { outputText } = ts.transpileModule(source, { compilerOptions: { target: ts.ScriptTarget.ES2022, module: ts.ModuleKind.ES2022 } });
const { buildTurnoverMap } = await import("data:text/javascript;base64," + Buffer.from(outputText).toString("base64"));
const item = (ticker, tradingValue, previousTradingValue, changeRate = 0) => ({ ticker, name: ticker, tradingValue, previousTradingValue, changeRate });

test("compares the same ETF universe and draws the arrow by weighted price return", () => {
  const map = buildTurnoverMap([
    item("XLK", 10, 40, 1), item("SOXX", 30, 20, -1), item("XLE", 60, 40, 2),
    item("XLV", 1000, null), item("XLF", null, 500), item("IBIT", 100, 0, 0.5), item("NEW", 10, 0),
  ]);
  assert.deepEqual([map.arrow.from.name, map.arrow.to.name], ["정보기술", "에너지"]);
  assert.equal(map.arrow.from.delta, -40);
  assert.equal(map.nodes.find(n => n.id === "IBIT").delta, 50);
  assert.equal(map.arrow.to.changeRate, 2);
  assert.equal(map.nodes.find(n => n.id === "SOXX").share, 15);
  assert.equal(map.arrow.from.changeRate, -0.5);
  assert.equal(map.nodes.find(n => n.id === "SOXX").groupShare, 75);
  assert.deepEqual([map.included, map.count, map.unmapped], [4, 6, ["NEW"]]);
});

test("missing or zero baselines allow current sizes without inventing flows", () => {
  const map = buildTurnoverMap([item("VUG", 60, null), item("JEPQ", 40, 0)]);
  assert.equal(map.arrow, null);
  assert.equal(map.nodes[0].share, 60);
  assert.ok(map.nodes.every(n => n.delta === null));
  assert.equal(buildTurnoverMap([item("XLE", 0, 15)]).nodes.length, 0);
});

test("larger absolute trading values with identical shares generate no rotation", () => {
  const map = buildTurnoverMap([item("XLE", 20, 10), item("XLK", 100, 50)]);
  assert.equal(map.comparable, true);
  assert.equal(map.arrow, null);
});
