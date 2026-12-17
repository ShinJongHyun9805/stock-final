import type { EtfBarometerGroup } from "./model";
import { groupBarometerItems } from "./turnover-map";

export interface Bar {
  open: number | null;
  high: number | null;
  low: number | null;
  volume: number;
  date: string;
  previousDate: string | null;
  close: number;
}

export interface EtfHistory {
  dates: string[];
  series: { ticker: string; bars: Bar[] }[];
}

function previousWeekday(date: string) {
  const day = new Date(date + "T00:00:00Z");
  do {
    day.setUTCDate(day.getUTCDate() - 1);
  } while (day.getUTCDay() === 0 || day.getUTCDay() === 6);
  return day.toISOString().slice(0, 10);
}

export function buildDailyTable(categories: EtfBarometerGroup[], history: EtfHistory) {
  const { buckets: groups, unmapped } = groupBarometerItems(categories.flatMap(category => category.items));
  if (unmapped.length) {
    groups.push({ name: "미분류", items: unmapped.map(([, item]) => item) });
  }
  const dates = history.dates.slice(-7);
  const rows = new Map(history.series.map(({ ticker, bars }) => {
    // The eighth close is needed for the first visible day's return.
    const byDate = new Map(bars.slice(-8).map(bar => [bar.date, bar]));
    const cells = dates.map((date, index) => {
      const bar = byDate.get(date);
      if (!bar) return null;
      const priorDate = index > 0 ? dates[index - 1] : history.dates.at(-8);
      const prior = priorDate && byDate.get(priorDate);
      const linked = prior && (bar.previousDate ?? previousWeekday(date)) === priorDate;
      const changeRate = linked && prior.close > 0 ? (bar.close / prior.close - 1) * 100 : null;
      return { close: bar.close, changeRate };
    });
    return [ticker.trim().toUpperCase(), cells] as const;
  }));
  return { dates, groups, rows };
}

export type DailyTable = ReturnType<typeof buildDailyTable>;
