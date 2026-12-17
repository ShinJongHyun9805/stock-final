import type { EtfHistory } from "../barometer/daily-table";
import { buildTurnoverMap, groups, type TurnoverNode } from "../barometer/turnover-map";
import { analyzeMarket } from "../ranking/analysis";
import { rank } from "../ranking/score";

function endpoint(node: TurnoverNode, nodes: TurnoverNode[]) {
  return { sector: node.name, tickers: nodes.filter(n => n.parent === node.id).map(n => n.id),
    rate: node.changeRate!, value: node.value, growth: node.growth! };
}

export function buildHistory(history: EtfHistory, progress?: (count: number) => void) {
  const { dates, series } = history;
  const symbols = groups.flatMap(g => g.tickers);
  const reference = series.find(s => s.ticker === "SOXX");
  if (dates.length < 201 || reference?.bars.length !== dates.length ||
      series.length !== symbols.length || symbols.some(t => !series.some(s => s.ticker === t))) {
    throw new Error("ETF 27개 및 SOXX 기준 거래일을 확인하세요.");
  }
  const indexed = series.map(({ ticker, bars }) => {
    const start = ticker === "IBIT" ? dates.findIndex(date => date >= "2024-01-11") : 0;
    if (start < 0 || bars.length !== dates.length - start) throw new Error(ticker + " 일봉 수 불일치");
    bars.forEach((b, i) => {
      const j = start + i;
      if (dates[j] !== b.date || (i && (b.previousDate !== dates[j-1] || b.date <= dates[j-1])) ||
          ![b.open,b.high,b.low,b.close,b.volume].every(n => n != null && n > 0 && Number.isFinite(n)) ||
          b.high! < Math.max(b.open!, b.close) || b.low! > Math.min(b.open!, b.close)) {
        throw new Error(ticker + " 일봉 오류 " + b.date);
      }
    });
    return { ticker, bars, start };
  });
  return dates.map((date, i) => {
    const items = indexed.flatMap(({ ticker, bars, start }, id) => {
      const bar = bars[i-start], prev = bars[i-start-1];
      if (!prev) return [];
      const change = bar.close - prev.close;
      return [{ ticker, etfId: id, name: ticker, price: bar.close, basePrice: prev.close, change,
        changeRate: Number((100 * change / prev.close).toFixed(8)), volume: bar.volume,
        tradingValue: Number((bar.close * bar.volume).toFixed(4)),
        previousTradingValue: Number((prev.close * prev.volume).toFixed(4)), status: "OK", message: null }];
    });
    const { arrow, nodes } = buildTurnoverMap(items);
    const rotation = arrow && { from: endpoint(arrow.from, nodes), to: endpoint(arrow.to, nodes) };
    const window = indexed.filter(s => i - s.start >= 199).map(({ ticker, bars, start }) =>
      ({ ticker, bars: bars.slice(i-start-199, i-start+1) }));
    const market = analyzeMarket({ dates: dates.slice(Math.max(0, i-199), i+1), series: window }, []);
    if (market.excluded.length) throw new Error(date + " 순위 계산 실패");
    const ranking = rank(market.rows).map(({ ticker, total, position, parts }) => ({ ticker, total, position, parts }));
    const prices = Object.fromEntries(indexed.filter(s => s.start <= i).map(({ticker, bars, start}) => {
      const b = bars[i-start];
      return [ticker, { open: b.open!, close: b.close }];
    }));
    if (i % 25 === 0) progress?.(i);
    return { date, rotation, ranking, prices };
  });
}

export type Day = ReturnType<typeof buildHistory>[number];
