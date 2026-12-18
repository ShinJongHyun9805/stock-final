import { simulate } from "./engine";
import type { Day } from "./history";

type Destination = NonNullable<Day["rotation"]>["to"];
type Rule = [string, (target: Destination, day: Day) => boolean];
const topFive = (target: Destination, day: Day) =>
  day.ranking.some(r => r.position <= 5 && target.tickers.includes(r.ticker));

export const rules: Rule[] = [
  ["전체 화살표", () => true],
  ["거래대금 증가 50% 미만", t => t.growth < 50],
  ["거래대금 증가 50% 이상 ~ 100% 미만", t => t.growth >= 50 && t.growth < 100],
  ["거래대금 증가 100% 이상", t => t.growth >= 100],
  ["상승률 1% 미만", t => t.rate < 1],
  ["상승률 1% 이상 ~ 2% 미만", t => t.rate >= 1 && t.rate < 2],
  ["상승률 2% 이상", t => t.rate >= 2],
  ["5위 이내 ETF 포함", topFive],
  ["5위 이내 ETF 없음", (t,d) => !topFive(t,d)],
];

function measure(days: Day[], fee: number, match: Rule[1]) {
  const filtered = days.map(d => d.rotation && !match(d.rotation.to,d) ? {...d,rotation:null} : d);
  const {trades,total,cagr,mdd,winRate} = simulate(filtered,"rotation",1,fee);
  const best = trades.reduce((v,t) => Math.max(v,t.net),0);
  return {count:trades.length,total,cagr,mdd,winRate,profit:Math.round(total*10_000_000),
    withoutBest:(1+total)/(1+best)-1};
}

export function rotationStudy(days: Day[], fee: number) {
  const first = days.findIndex(d => d.ranking.length > 0);
  const split = days.findIndex(d => d.date >= "2026-01-01");
  if (first < 0 || split <= first+1) return null;
  // Split by execution date. The last training close signals the first test trade.
  const training = days.slice(first,split);
  const testing = days.slice(split-1);
  const train = rules.map(([,match]) => measure(training,fee,match));
  const candidate = train.map((r,i) => ({...r,i}))
    .filter(r => r.i > 0 && r.count >= 30 && r.mdd >= -0.1 && r.total > 0)
    .sort((a,b) => b.total-a.total)[0]?.i;
  const rows = rules.map(([label,match],i) => ({
    label, selected:i===candidate, train:train[i], test:measure(testing,fee,match), full:measure(days,fee,match),
  }));
  return {rows,trainStart:training[1].date,trainEnd:training.at(-1)!.date,
    testStart:testing[1].date,testEnd:testing.at(-1)!.date};
}
