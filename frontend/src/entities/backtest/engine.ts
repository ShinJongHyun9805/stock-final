export { compare } from "./comparison";
import type { Day } from "./history";

export const strategies = {
  breakout: "20일 고점 돌파 · 거래대금 1.5배 이상",
  rsi: "RSI 상승 신호 25점", rebound: "상승 추세 중 반등",
  top: "상위 3개", bottom: "하위 3개", rotation: "화살표 도착", combined: "도착 ∩ 5위 이내", all: "순위 대상 전체",
};
export type Strategy = keyof typeof strategies;

export function breakoutPicks(day: Day, minimum: number) {
  return day.breakouts.filter(b => b.multiple >= minimum).map(b => b.ticker);
}

export function select(day: Day, strategy: Strategy) {
  const ranked = day.ranking.map(r => r.ticker);
  const targets = day.rotation?.to.tickers ?? [];
  switch (strategy) {
    case "breakout": return breakoutPicks(day, 1.5);
    case "rsi": return day.ranking.filter(r => r.parts.rsi === 25).map(r => r.ticker);
    case "rebound": return day.ranking.filter(r => r.parts.trend === 15 && r.parts.stoch === 15).map(r => r.ticker);
    case "top": return ranked.slice(0, 3);
    case "bottom": return ranked.slice(-3);
    case "rotation": return targets;
    case "combined": return day.ranking.filter(r => r.position <= 5 && targets.includes(r.ticker)).map(r => r.ticker);
    case "all": return ranked;
  }
}

// Each block starts flat. The signal is known at the prior close, never at the fill.
export function simulate(days: Day[], strategy: Strategy, holding = 5, feeBps = 5) {
  return simulatePicks(days,strategy,holding,feeBps,d => select(d,strategy));
}

export function simulatePicks<T extends string>(days: Day[], strategy: T, holding: number, feeBps: number,
  pick: (signal: Day) => string[], allocation = 1) {
  if (!(allocation > 0 && allocation <= 1)) throw new Error("투자 비중 오류");
  if (!Number.isInteger(holding) || holding < 1 || !Number.isFinite(feeBps) || feeBps < 0 || feeBps >= 10000) {
    throw new Error("보유 기간 또는 거래비용 오류");
  }
  const start = days.findIndex(d => d.ranking.length > 0);
  if (start < 0 || start + holding >= days.length) throw new Error("완료된 보유 구간이 없습니다.");
  const fee = feeBps / 10000;
  let equity = 1, peak = 1, mdd = 0, costs = 0;
  const curve = [{ date: days[start].date, equity }];
  const trades = [];
  let blocks = 0;
  for (let i = start; i + holding < days.length; i += holding) {
    const signal = days[i], entry = days[i+1], exit = days[i+holding];
    const picks = pick(signal);
    const initial = equity;
    blocks++;
    const cash = initial * (1-allocation);
    const units = picks.map(t => initial * allocation / picks.length / (1 + fee) / entry.prices[t].open);
    for (let j = i+1; j <= i+holding; j++) {
      if (picks.length) {
        equity = picks.reduce((sum,t,k) => sum + units[k] * days[j].prices[t].close, 0);
        if (j === i+holding) equity *= 1 - fee;
        equity += cash;
        if (!Number.isFinite(equity) || equity <= 0) throw new Error("체결 가격 오류 " + days[j].date);
      }
      peak = Math.max(peak, equity);
      mdd = Math.min(mdd, equity / peak - 1);
      curve.push({ date: days[j].date, equity });
    }
    if (picks.length) costs += initial * allocation * fee / (1 + fee) + (equity-cash) * fee / (1 - fee);
    if (picks.length) trades.push({ signal: signal.date, entry: entry.date, exit: exit.date, picks, net: equity / initial - 1 });
  }
  const years = (Date.parse(curve.at(-1)!.date) - Date.parse(curve[0].date)) / 86400000 / 365.25;
  const wins = trades.filter(t => t.net > 0), losses = trades.filter(t => t.net < 0);
  const mean = (rows: { net: number }[]) => rows.reduce((sum, t) => sum + t.net, 0) / rows.length;
  return { strategy, curve, trades, blocks, total: equity - 1, cagr: equity ** (1 / years) - 1, mdd,
    winRate: trades.length ? wins.length / trades.length : null,
    payoff: wins.length && losses.length ? mean(wins) / -mean(losses) : null,
    costs };
}

export function dayTradeReport(results: ReturnType<typeof simulate>[]) {
  return results.map(({strategy,curve,total,cagr,mdd,trades}) => {
    const elapsed = Date.parse(curve.at(-1)!.date) - Date.parse(curve[0].date);
    const enough = elapsed >= 365 * 86400000;
    return {
      strategy, profit: Math.round(total * 10_000_000), cagr, mdd,
      trades: trades.length,
      status: !enough ? "1년 미만" : cagr >= 0.2 && mdd >= -0.1 ? "종가 기준 충족" : "미달",
    };
  });
}
