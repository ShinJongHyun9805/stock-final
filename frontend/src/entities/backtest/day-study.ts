import type { Bar, EtfHistory } from "../barometer/daily-table";
import { breakoutPicks, select, simulatePicks, strategies, type Strategy } from "./engine";
import type { Day } from "./history";
import { rules } from "./rotation-study";

export function dailyFeatures(bars: Bar[]) {
  const today = bars.at(-1)!, prev = bars.at(-2)!, before = bars.at(-3)!;
  const ma = (n: number, end = bars.length) =>
    bars.slice(end-n,end).reduce((sum,b) => sum+b.close,0)/n;
  const m20 = ma(20), m60 = ma(60), m200 = ma(200);
  const trend = m20 > m60 && m60 > m200;
  const bounce = today.close > prev.close && today.close > today.open!;
  const pullback = trend && prev.close < before.close &&
    Math.abs(prev.close/ma(20,bars.length-1)-1) <= 0.01 && bounce;
  return {pullback, quiet: pullback && prev.volume < before.volume, trend, bounce,
    down: today.close < prev.close, above: today.close > m200,
    change: (today.close-prev.close) / prev.close, previous: prev.close / before.close - 1,
    week: today.close / bars.at(-6)!.close - 1,
    lower: today.close <= today.low! + (today.high!-today.low!)*0.2,
    surge: today.volume >= 1.5*prev.volume};
}

type Feature = ReturnType<typeof dailyFeatures> & {ticker:string};
type Picker = (d: Day, rows: Feature[]) => string[];
const filters: [string,(r:Feature)=>boolean][] = [
  ["정배열 20일선 눌림 반등",r=>r.pullback],
  ["정배열 20일선 눌림 거래량 감소 후 반등",r=>r.quiet],
  ["정배열 이틀 하락",r=>r.trend && r.down && r.previous<0],
  ["정배열 2% 급락",r=>r.trend && r.change<=-0.02],
  ["2% 급락",r=>r.change<=-0.02],
  ["3% 급락",r=>r.change<=-0.03],
  ["2% 급락 거래량 급증",r=>r.change<=-0.02 && r.surge],
  ["2% 급락 저가권 마감",r=>r.change<=-0.02 && r.lower],
  ["200일선 위 2% 급락",r=>r.above && r.change<=-0.02],
  ["2% 급락 후 반등",r=>r.previous<=-0.02 && r.bounce],
  ["5일 5% 하락",r=>r.week<=-0.05],
  ["200일선 위 5일 5% 하락",r=>r.above && r.week<=-0.05],
];
const tickers = (rows: Feature[]) => rows.map(r=>r.ticker);
const candidates: [string,Picker,number?][] = [];
for (const k of Object.keys(strategies) as Strategy[]) candidates.push([strategies[k],d=>select(d,k)]);
for (const [label,match] of rules.slice(1)) candidates.push(["도착 "+label,d=>
  d.rotation && match(d.rotation.to,d) ? d.rotation.to.tickers : []]);
for (const kind of ["support","divergence"] as const) for (const n of [2,3,4])
  candidates.push([kind+n,d=>d.touches.filter(t=>t[kind]===n).map(t=>t.ticker)]);
for (const n of [0,2]) candidates.push(["돌파 "+n,d=>breakoutPicks(d,n)]);
for (const [label,match] of filters) candidates.push([label,(_,rows)=>tickers(rows.filter(match))]);
candidates.push(["화살표 출발",d=>d.rotation?.from.tickers ?? []],
  ["하락률 상위 3개",(_,rows)=>tickers(rows.filter(r=>r.down).sort((a,b)=>a.change-b.change).slice(0,3))],
  ["80% 이상 동반 하락 후 전체",(_,rows)=>rows.filter(r=>r.down).length>=rows.length*0.8 ? tickers(rows):[]]);
for (const breadth of [70,80,90]) for (const drop of [1,2,3]) {
  const pick: Picker = (_,rows)=>rows.filter(r=>r.down).length*100 >= rows.length*breadth ?
    tickers(rows.filter(r=>r.change <= -drop/100 + 1e-12)) : [];
  for (const allocation of [1,0.8]) candidates.push([
    `${breadth}% 동반 하락 · ${drop}% 이상 하락 종목 · 투자 ${allocation*100}%`,pick,allocation]);
}

export function dayStudy(days: Day[], series: EtfHistory["series"], fee: number) {
  const first = days.findIndex(d=>d.ranking.length);
  const split = days.findIndex(d=>d.date >= "2026-01-01");
  if (first<0 || first+1>=days.length) return [];
  const indexed = series.map(({ticker,bars})=>({ticker,bars,index:new Map(bars.map((b,i)=>[b.date,i]))}));
  const features = new Map(days.slice(first).map(d=>[d,indexed.flatMap(({ticker,bars,index})=>{
    const end = index.get(d.date);
    return end==null || end<199 ? [] : [{ticker,...dailyFeatures(bars.slice(end-199,end+1))}];
  })]));
  return candidates.map(([label,pick,allocation])=>{
    const run = (period:Day[],bps=fee)=>simulatePicks(period,label,1,bps,d=>pick(d,features.get(d)!),allocation);
    const {total,cagr,mdd,winRate,trades} = run(days);
    const best = trades.reduce((v,t)=>Math.max(v,t.net),0);
    return {label,total,cagr,mdd,winRate,count:trades.length,profit:Math.round(total*1e7),
      early:split>first+1 ? run(days.slice(0,split)).total:null,
      late:split>first ? run(days.slice(split-1)).total:null,
      stress:run(days,fee*2).total,withoutBest:(1+total)/(1+best)-1};
  }).sort((a,b)=>b.total-a.total);
}
