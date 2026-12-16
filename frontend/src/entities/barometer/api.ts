import { buildDailyTable, type EtfHistory } from "./daily-table";
import { apiFetch } from "@/src/shared/api/client";
import type { BarometerPeriod, EtfBarometer, EtfBarometerView, EtfStock } from "@/src/entities/barometer/model";

export function getLatestEtfBarometer(signal?: AbortSignal): Promise<EtfBarometer> {
  return apiFetch<EtfBarometer>("/api/v1/barometer/etfs", { signal });
}

export function getEtfBarometer(period: BarometerPeriod, signal?: AbortSignal, asOf?: string): Promise<EtfBarometerView> {
  return apiFetch<EtfBarometerView>(`/api/v1/barometer/etfs/periods/${period}${asOf ? "?asOf=" + encodeURIComponent(asOf) : ""}`, { signal });
}

export async function getDailyTable(signal?: AbortSignal, asOf?: string) {
  const query = asOf ? "?asOf=" + encodeURIComponent(asOf) : "";
  const [catalog, history] = await Promise.all([
    getLatestEtfBarometer(signal),
    apiFetch<EtfHistory>(`/api/v1/barometer/etfs/history${query}`, { signal }),
  ]);
  return buildDailyTable(catalog.groups, history);
}

export function getEtfStocks(etfId: number, signal: AbortSignal) {
  return apiFetch<EtfStock[]>(`/api/v1/barometer/etfs/${etfId}/stocks`, { signal });
}
