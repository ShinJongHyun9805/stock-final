import type { Day } from "./history";

export function leaders(days: Day[], i: number) {
  if (i < 199) throw Error("200거래일 필요");
  return days[i].ranking.map(({ ticker }) => {
    const close = days[i].prices[ticker].close;
    let sum = 0;
    for (let j = i - 199; j <= i; j++) sum += days[j].prices[ticker].close;
    return { ticker, rising: close > sum / 200, gain: close / days[i-126].prices[ticker].close - 1 };
  }).filter(r => r.rising && r.gain > 0)
    .sort((a,b) => b.gain - a.gain || a.ticker.localeCompare(b.ticker))
    .slice(0,5).map(r => r.ticker);
}

// Trade only changes in holdings. Unfilled slots stay in cash.
function portfolio(days: Day[], first: number, last: number, fee: number, active: boolean) {
  let cash = 1, peak = 1, mdd = 0, equity = 1, costs = 0;
  const units = new Map<string, number>();
  for (let i = first; i <= last; i++) {
    const prices = days[i].prices;
    const value = (field: "open" | "close") => Array.from(units)
      .reduce((v,[ticker,n]) => v + n * prices[ticker][field], 0);
    if (i === first || (active && (i-first)%20 === 0)) {
      const picks = active ? leaders(days,i-1) : Object.keys(days[i-1].prices);
      const before = cash + value("open");
      const old = Array.from(units).map(([t,n]) => n * prices[t].open);
      const names = Array.from(units.keys());
      const slots = active ? 5 : picks.length;
      // Solve target size after fees, including both buys and sells.
      const turnover = (size: number) =>
        names.reduce((v,t,k) => v + Math.abs(old[k] - (picks.includes(t) ? size : 0)),0)
        + picks.filter(t => !units.has(t)).length * size;
      let low = 0, high = before / slots;
      for (let k = 0; k < 50; k++) {
        const mid = (low + high) / 2;
        if (mid * slots + fee * turnover(mid) <= before) low = mid;
        else high = mid;
      }
      const cost = fee * turnover(low);
      costs += cost;
      cash = before - cost - low * picks.length;
      units.clear();
      for (const t of picks) units.set(t,low / prices[t].open);
    }
    const held = value("close");
    const exit = i === last ? held * fee : 0;
    costs += exit;
    equity = cash + held - exit;
    if (!Number.isFinite(equity) || equity <= 0) throw Error("가격 오류 " + days[i].date);
    peak = Math.max(peak,equity);
    mdd = Math.min(mdd,equity/peak-1);
  }
  return {total:equity-1,mdd,costs};
}

export function compare(days: Day[], feeBps: number) {
  if (!Number.isFinite(feeBps) || feeBps < 0 || feeBps >= 10000) throw Error("비용 오류");
  const first = days.findIndex((d,i) => i >= 199 && d.ranking.length === 27) + 1;
  if (!first || first >= days.length) return [];
  const split = days.findIndex(d => d.date >= "2026-01-01");
  const last = days.length-1;
  const ranges = [[first,last]];
  if (split > first) ranges.push([first,split-1],[split,last]);
  return ranges.map(([a,b]) => {
    const fee = feeBps/10000;
    const starts = Math.min(20,b-a+1);
    let wins = 0;
    for (let j = a; j < a + starts; j++) {
      if (portfolio(days,j,b,fee,true).total > portfolio(days,j,b,fee,false).total) wins++;
    }
    return { starts, wins,
    start:days[a].date,end:days[b].date,
    hold:portfolio(days,a,b,feeBps/10000,false),
    trend:portfolio(days,a,b,feeBps/10000,true),
    };
  });
}
