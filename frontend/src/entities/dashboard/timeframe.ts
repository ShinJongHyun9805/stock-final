export const CHART_TIMEFRAMES = { "1D": "일봉", "1": "1분봉", "3": "3분봉", "5": "5분봉" } as const;
export type ChartTimeframe = keyof typeof CHART_TIMEFRAMES;
export const TIMEFRAME_ORDER: readonly ChartTimeframe[] = ["1D", "1", "3", "5"];

const daily = new Intl.DateTimeFormat("ko-KR", { dateStyle: "medium", timeZone: "UTC" });
const minutes = new Intl.DateTimeFormat("ko-KR", {
  dateStyle: "medium", timeStyle: "short", timeZone: "Asia/Seoul", hourCycle: "h23",
});

export function barDateFormat(timeframe: ChartTimeframe) {
  return timeframe === "1D" ? daily : minutes;
}
