import { buildHistory } from "@/src/entities/backtest/history";
import type { EtfHistory } from "@/src/entities/barometer/daily-table";

self.onmessage = ({ data }: MessageEvent<EtfHistory>) => {
  try {
    const days = buildHistory(data, n => self.postMessage({ progress: Math.round(100 * n / data.dates.length) }));
    self.postMessage({ days });
  } catch (error) {
    self.postMessage({ error: String(error) });
  }
};
