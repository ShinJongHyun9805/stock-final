import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import ts from "typescript";

const source = readFileSync(new URL("../src/entities/barometer/turnover-map.ts", import.meta.url), "utf8");
const { outputText } = ts.transpileModule(source, { compilerOptions: { target: ts.ScriptTarget.ES2022, module: ts.ModuleKind.ES2022 } });
const { buildTurnoverMap, groups } = await import("data:text/javascript;base64," + Buffer.from(outputText).toString("base64"));
const item = (ticker, tradingValue, previousTradingValue, changeRate = 0) => ({ ticker, name: ticker, tradingValue, previousTradingValue, changeRate });

test("compares the same ETF universe and preserves price labels and draws the separate rotation arrow", () => {
  const map = buildTurnoverMap([
    item("XLK", 10, 40, 1), item("SOXX", 30, 20, -1), item("XLE", 60, 40, 2),
    item("XLV", 1000, null), item("XLF", null, 500), item("IBIT", 100, 0, 0.5), item("NEW", 10, 0),
  ]);
  assert.deepEqual([map.arrow.from.name, map.arrow.to.name], ["반도체", "에너지"]);
  assert.equal(map.arrow.from.delta, -5);
  assert.equal(map.nodes.find(n => n.id === "IBIT").delta, 50);
  assert.equal(map.arrow.to.changeRate, 2);
  assert.equal(map.nodes.find(n => n.id === "SOXX").share, 15);
  assert.equal(map.arrow.from.changeRate, -1);
  assert.equal(map.nodes.find(n => n.id === "SOXX").groupShare, 100);
  assert.deepEqual([map.included, map.count, map.unmapped], [4, 6, ["NEW"]]);
});

test("rotation ranks both directions by absolute price change times positive turnover growth", () => {
  const { arrow } = buildTurnoverMap([
    item("IBIT", 12317, 10000, -3.54), item("XLY", 17161, 10000, -0.29),
    item("SOXX", 18858, 10000, 6.57), item("XLC", 19395, 10000, 0.73),
    item("XLK", 10100, 10000, -10), item("XLV", 10100, 10000, 12),
  ]);
  assert.deepEqual([arrow.from.name, arrow.to.name], ["디지털자산", "반도체"]);
  assert.ok(Math.abs(arrow.from.score - 3.54 * 23.17) < 1e-9);
  assert.ok(Math.abs(arrow.to.score - 6.57 * 88.58) < 1e-9);
});

test("missing or zero baselines allow current sizes without inventing flows", () => {
  const map = buildTurnoverMap([item("VUG", 60, null), item("JEPQ", 40, 0)]);
  assert.equal(map.arrow, null);
  assert.equal(map.nodes[0].share, 60);
  assert.ok(map.nodes.every(n => n.delta === null));
  assert.equal(buildTurnoverMap([item("XLE", 0, 15)]).nodes.length, 0);
});

test("flat prices cannot be arrow endpoints even with turnover growth", () => {
  const map = buildTurnoverMap([item("XLE", 20, 10), item("XLK", 100, 50)]);
  assert.equal(map.comparable, true);
  assert.equal(map.arrow, null);
});

test("all 27 ETFs map uniquely to 22 groups with eight distinct technology and theme labels", () => {
  const tickers = groups.flatMap(group => group.tickers);
  assert.equal(groups.length, 22);
  assert.equal(tickers.length, 27);
  assert.equal(new Set(tickers).size, 27);
  const map = buildTurnoverMap(tickers.map(ticker => item(ticker, 1, 1)));
  const expected = { XLK: "정보기술", SOXX: "반도체", SKYY: "클라우드", CIBR: "사이버보안",
    AIQ: "인공지능", BOTZ: "로봇", URA: "원자력", ARKK: "혁신기술" };
  for (const [ticker, group] of Object.entries(expected)) {
    assert.equal(map.nodes.find(node => node.id === ticker).parent, "group-" + group);
  }
});

test("uses the same period for price direction, turnover growth and group weights", () => {
  const map = buildTurnoverMap([
    item("VIG", 450, 100, -10), item("SCHD", 120, 100, 20), item("JEPQ", 10000, null, 40),
    item("XLU", 210, 100, 10), item("SOXX", 10000, 9000, -2), item("XLF", 9000, 7000, 2),
    item("BOTZ", 9000, 1, 0), item("URA", 10000, 0, 11),
  ]);
  assert.equal(map.arrow.from.name, "배당·인컴");
  assert.equal(map.arrow.from.growth, 185);
  assert.equal(map.arrow.to.name, "유틸리티");
  assert.equal(map.arrow.to.growth.toFixed(2), "110.00");
  assert.equal(buildTurnoverMap([item("XLK", 30, 10, -1), item("XLE", 10, 20, 1)]).arrow, null);
});

test("daily rotation history uses the same group labels and tickers as the map", () => {
  const file = new URL("../../backend/stock-bo-app/src/main/resources/etf-rotation-groups.json", import.meta.url);
  assert.deepEqual(JSON.parse(readFileSync(file, "utf8")), groups);
});
