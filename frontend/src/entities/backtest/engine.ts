import type { Day } from "./history";

export const strategies = {
  top: "상위 3개", bottom: "하위 3개", rotation: "화살표 도착", combined: "도착 ∩ 5위 이내", all: "순위 대상 전체",
};
export type Strategy = keyof typeof strategies;

function select(day: Day, strategy: Strategy) {
  const ranked = day.ranking.map(r => r.ticker);
  const targets = day.rotation?.to.tickers ?? [];
  switch (strategy) {
    case "top": return ranked.slice(0, 3);
    case "bottom": return ranked.slice(-3);
    case "rotation": return targets;
    case "combined": return day.ranking.filter(r => r.position <= 5 && targets.includes(r.ticker)).map(r => r.ticker);
    case "all": return ranked;
  }
}

// Each block starts flat. The signal is known at the prior close, never at the fill.
export function simulate(days: Day[], strategy: Strategy, holding = 5, feeBps = 5) {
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
    const picks = select(signal, strategy);
    const initial = equity;
    blocks++;
    const units = picks.map(t => initial / picks.length / (1 + fee) / entry.prices[t].open);
    for (let j = i+1; j <= i+holding; j++) {
      if (picks.length) {
        equity = picks.reduce((sum,t,k) => sum + units[k] * days[j].prices[t].close, 0);
        if (j === i+holding) equity *= 1 - fee;
        if (!Number.isFinite(equity) || equity <= 0) throw new Error("체결 가격 오류 " + days[j].date);
      }
      peak = Math.max(peak, equity);
      mdd = Math.min(mdd, equity / peak - 1);
      curve.push({ date: days[j].date, equity });
    }
    if (picks.length) costs += initial * fee / (1 + fee) + equity * fee / (1 - fee);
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
