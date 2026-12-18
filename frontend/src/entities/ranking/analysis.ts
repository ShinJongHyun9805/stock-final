import type { Bar, EtfHistory } from "../barometer/daily-table";
import { groups } from "../barometer/turnover-map";
import { calculateDirectionalMovement } from "../dashboard/directionalMovement";
import { evaluateLine } from "../dashboard/rsi-pivot/trendlines";
import { analyzeRsiPivots, calculateWilderRsi } from "../dashboard/rsi-pivot/analyze";
import { shortStochasticK } from "../dashboard/rsi-pivot/followUp";
import { RSI_PIVOT_SETTINGS, type Trendline, SHORT_STOCHASTIC_PERIODS, type AnalysisBar } from "../dashboard/rsi-pivot/model";

type Candle = Bar & AnalysisBar & { open: number };
type Benchmark = { tradeDate: string; close: number };
const sessions = 200;
const average = (values: number[]) => values.reduce((sum, n) => sum + n, 0) / values.length;
const change = (value: number, base: number) => (value / base - 1) * 100;

function complete(bar: Bar): bar is Bar & { open: number; high: number; low: number } {
  const { open, high, low, close, volume } = bar;
  return open != null && high != null && low != null &&
    [open, high, low, close, volume].every(n => Number.isFinite(n) && n > 0) &&
    high >= Math.max(open, close) && low <= Math.min(open, close);
}

// Count a retest on the day it enters the zone, never retrospectively at a pivot.
export function newTouch(line: Trendline | null, last: number, confirmed = line?.formedAt.index) {
  if (!line || line.endedAt || confirmed == null || confirmed > last) return 0;
  if (confirmed === last) return 2;
  const count = line.touches.length;
  return (count === 3 || count === 4) && line.touches[count-1].index === last ? count : 0;
}

export function fourthContext(bars: Candle[], line: Trendline) {
  const [,,third,fourth] = line.touches;
  const high = (a: number,b: number) => Math.max(...bars.slice(a,b).map(bar => bar.high));
  return {thirdDate:bars[third.index].date, priorHigh:high(line.end.index+1,third.index),
    reboundHigh:high(third.index+1,fourth.index)};
}

function rsiSignals(symbol: string, bars: Candle[]) {
  const rsi = calculateWilderRsi(bars, RSI_PIVOT_SETTINGS.rsiPeriod);
  const result = analyzeRsiPivots({ symbol, bars, rsi });
  const last = bars.length - 1;
  const signal = result.divergence.confirmed;
  const line = signal && evaluateLine(bars, rsi, signal.first.rsi, signal.second.rsi,
    new Map(result.rsiPivots.confirmed.filter(p => p.kind === "low").map(p => [p.index,p])),
    last, RSI_PIVOT_SETTINGS, -1);
  const bull = result.divergence.confirmed?.confirmedAt?.index ?? -1;
  const bear = result.bearishDivergence.confirmed?.confirmedAt?.index ?? -1;
  const divergence = Math.sign(bull - bear);
  const support = result.supportFollowUp;
  const breakout = result.breakoutFollowUp;
  const breakdown = result.breakdownFollowUp;
  // Only confirmed events from the last five sessions contribute to trend points.
  const events: { index: number; direction: number; label: string }[] = [];
  if (support?.finalized && support.state !== "TOUCH") {
    events.push({ index: support.event.index, direction: support.state === "BROKEN" ? -1 : 1,
      label: { REBOUNDED: "지지 반등", RECOVERED: support.l3Candidate ? "L3 회복" : "지지 회복", BROKEN: "지지 이탈" }[support.state] });
  }
  if (breakout && (breakout.state === "WAITING" || breakout.state === "HOLDING")) {
    events.push({ index: breakout.confirmedAt.index, direction: 1, label: "저항 돌파" });
  }
  if (breakdown && (breakdown.state === "WAITING" || breakdown.state === "HOLDING")) {
    events.push({ index: breakdown.confirmedAt.index, direction: -1, label: "지지 이탈" });
  }
  const event = events.filter(e => e.index > last - 5).sort((a, b) => b.index - a.index)[0];
  const fourth = line && newTouch(line,last,bull) === 4 ? fourthContext(bars,line) : null;
  return { fourth, supportTouch: newTouch(result.support,last), divergenceTouch: newTouch(line,last,bull),
    value: result.currentRsi!, divergence, direction: event?.direction ?? 0,
    signal: event?.label ?? (support?.state === "TOUCH" && support.event.index === last ? "지지 접촉" : "중립") };
}

function stochastic(bars: Candle[], index: number) {
  const k = shortStochasticK(bars, index)!;
  const d = average(Array.from({ length: SHORT_STOCHASTIC_PERIODS.dLength }, (_, i) => shortStochasticK(bars, index - i)!));
  return { k, d };
}

function analyze(ticker: string, bars: Candle[], spyReturn: number | null) {
  const end = bars.length - 1;
  const last = bars[end];
  const previous = bars[end - 1];
  const ma = (period: number) => average(bars.slice(-period).map(b => b.close));
  const movement = calculateDirectionalMovement(bars, 14, 14);
  const { k, d } = stochastic(bars, end);
  const prior = stochastic(bars, end - 1);
  const cross = k > d && prior.k <= prior.d ? 1 : k < d && prior.k >= prior.d ? -1 : 0;
  const performance = change(last.close, bars[end - 20].close);
  return {
    ticker, sector: groups.find(g => g.tickers.includes(ticker))?.name ?? "미분류",
    close: last.close, change: change(last.close, previous.close),
    turnover: change(last.close * last.volume, previous.close * previous.volume),
    volumeRatio: last.volume / average(bars.slice(-21, -1).map(b => b.volume)),
    rsi: rsiSignals(ticker, bars), k, d, cross,
    plus: movement.plusDi[end]!, minus: movement.minusDi[end]!, adx: movement.adx[end]!,
    ma20: ma(20), ma60: ma(60), ma200: ma(200),
    performance, excess: spyReturn === null ? null : performance - spyReturn,
  };
}

export type Indicators = ReturnType<typeof analyze>;

export function analyzeMarket(history: EtfHistory, spy: Benchmark[], asOf?: string) {
  const dates = history.dates.filter(date => !asOf || date <= asOf).slice(-sessions);
  const date = dates.at(-1);
  const benchmark = new Map(spy.map(b => [b.tradeDate, b.close]));
  const current = date && benchmark.get(date);
  const base = benchmark.get(dates[dates.length - 21]);
  const spyReturn = current && base && current > 0 && base > 0 && Number.isFinite(current / base)
    ? change(current, base) : null;
  const excluded: { ticker: string; reason: string }[] = [];
  const rows: Indicators[] = [];
  for (const { ticker, bars } of history.series) {
    const byDate = new Map(bars.map(b => [b.date, b]));
    const candles: Candle[] = [];
    let reason = dates.length < sessions ? "200거래일 미만" : "";
    for (const [i, day] of dates.entries()) {
      if (reason) break;
      const bar = byDate.get(day);
      if (!bar || !complete(bar)) reason = day + " 일봉 누락 또는 오류";
      else if (i > 0 && bar.previousDate !== dates[i - 1]) reason = day + " 전 거래일 불일치";
      else candles.push({ ...bar, time: Date.parse(day) });
    }
    if (reason) excluded.push({ ticker, reason });
    else rows.push(analyze(ticker, candles, spyReturn));
  }
  return { date, spyReturn, rows, excluded };
}
