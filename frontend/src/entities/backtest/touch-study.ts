import { simulatePicks } from "./engine";
import type { Day } from "./history";

export function touchStudy(days: Day[], feeBps: number) {
  const start = days.findIndex(d => d.ranking.length > 0);
  if (start < 0 || start + 1 >= days.length) return [];
  const fee = feeBps / 10000;
  const split = days.findIndex(d => d.date >= "2026-01-01");
  return (["divergence","support"] as const).flatMap(kind => [2,3,4].map(count => {
    const pick = (d: Day) => d.touches.filter(t => t[kind] === count).map(t => t.ticker);
    const run = (slice: Day[]) => simulatePicks(slice,kind,1,feeBps,pick);
    const {trades,total,cagr,mdd,winRate} = run(days);
    const later = split > start ? run(days.slice(split-1)) : null;
    // Overlapping horizons are descriptive event returns, not compounded trades.
    const horizons = [1,3,5].map(n => {
      const values: number[] = [];
      for (let i=start; i+n<days.length; i++) {
        const tickers = pick(days[i]);
        if (!tickers.length) continue;
        const gross = tickers.reduce((sum,t) =>
          sum + days[i+n].prices[t].close / days[i+1].prices[t].open,0) / tickers.length;
        values.push(gross*(1-fee)/(1+fee)-1);
      }
      return {n, size:values.length, mean:values.length ? values.reduce((a,b)=>a+b,0)/values.length : null};
    });
    return {kind,count,signals:trades.reduce((n,t)=>n+t.picks.length,0),sessions:trades.length,
      winRate,total,cagr,mdd,horizons,later:later && {sessions:later.trades.length,total:later.total},
      profit:Math.round(total*10_000_000)};
  }));
}
