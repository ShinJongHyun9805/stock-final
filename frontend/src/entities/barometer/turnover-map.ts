import type { EtfBarometerViewItem } from "./model";

const groups = [
  { name: "정보기술", tickers: ["XLK", "SOXX", "SKYY", "CIBR"] },
  { name: "헬스케어", tickers: ["XLV"] },
  { name: "금융", tickers: ["XLF"] },
  { name: "통신서비스", tickers: ["XLC"] },
  { name: "임의소비재", tickers: ["XLY"] },
  { name: "필수소비재", tickers: ["XLP"] },
  { name: "산업재", tickers: ["XLI"] },
  { name: "유틸리티", tickers: ["XLU"] },
  { name: "에너지", tickers: ["XLE"] },
  { name: "부동산", tickers: ["XLRE", "VNQ"] },
  { name: "소재", tickers: ["XLB"] },
  { name: "성장", tickers: ["VUG", "IWP"] },
  { name: "가치", tickers: ["VTV", "VOE"] },
  { name: "배당·인컴", tickers: ["VIG", "SCHD", "JEPQ"] },
  { name: "혁신 테마", tickers: ["AIQ", "BOTZ", "URA", "ARKK"] },
  { name: "디지털자산", tickers: ["IBIT"] },
];

export interface TurnoverNode {
  id: string;
  label: string;
  name: string;
  parent?: string;
  value: number;
  share: number;
  groupShare: number;
  delta: number | null;
  changeRate: number | null;
}

function valid(value: number | null | undefined): value is number {
  return value != null && Number.isFinite(value) && value >= 0;
}

const mappedTickers = new Set(groups.flatMap(group => group.tickers));
export function buildTurnoverMap(items: EtfBarometerViewItem[]) {
  const byTicker = new Map(items.map(item => [item.ticker.trim().toUpperCase(), item]));
  const buckets = groups.map(group => ({
    name: group.name,
    items: group.tickers.flatMap(ticker => byTicker.get(ticker) ?? []),
  }));
  const mappedItems = buckets.flatMap(group => group.items);
  const current = mappedItems.filter(item => valid(item.tradingValue));
  const matched = current.filter(item => valid(item.previousTradingValue));
  const prior = matched.reduce((sum, item) => sum + (item.previousTradingValue ?? 0), 0);
  const comparable = prior > 0 && matched.some(item => (item.tradingValue ?? 0) > 0);
  const included = new Set(comparable ? matched : current);
  const total = [...included].reduce((sum, item) => sum + (item.tradingValue ?? 0), 0);
  const nodes: TurnoverNode[] = [];
  const shareOf = (value: number) => total > 0 ? 100 * value / total : 0;
  const deltaOf = (value: number, previous: number) => comparable ? shareOf(value) - 100 * previous / prior : null;
  for (const bucket of buckets) {
    const members = bucket.items.filter(item => included.has(item));
    if (!members.length || total === 0) continue;
    const value = members.reduce((sum, item) => sum + (item.tradingValue ?? 0), 0);
    const previous = members.reduce((sum, item) => sum + (item.previousTradingValue ?? 0), 0);
    const priced = members.filter(item => item.changeRate != null && Number.isFinite(item.changeRate));
    const pricedValue = priced.reduce((sum, item) => sum + (item.tradingValue ?? 0), 0);
    const changeRate = pricedValue > 0
      ? priced.reduce((sum, item) => sum + item.changeRate! * (item.tradingValue ?? 0), 0) / pricedValue : null;
    const id = "group-" + bucket.name;
    nodes.push({ id, label: bucket.name, name: bucket.name, value, share: shareOf(value), groupShare: 100,
      delta: deltaOf(value, previous), changeRate });
    for (const item of members) {
      const amount = item.tradingValue!;
      nodes.push({ id: item.ticker, label: item.ticker, name: item.name, parent: id, value: amount,
        share: shareOf(amount), groupShare: value > 0 ? 100 * amount / value : 0,
        delta: deltaOf(amount, item.previousTradingValue ?? 0), changeRate: item.changeRate });
    }
  }
  const ranked = nodes.filter(node => !node.parent && node.changeRate != null)
    .sort((a, b) => a.changeRate! - b.changeRate!);
  const from = ranked[0], to = ranked.at(-1);
  const arrow = from && to && from.changeRate! < 0 && to.changeRate! > 0 ? { from, to } : null;
  return { nodes, arrow, comparable, included: included.size, count: mappedItems.length,
    unmapped: [...byTicker.keys()].filter(ticker => !mappedTickers.has(ticker)) };
}
