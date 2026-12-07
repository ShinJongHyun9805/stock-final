import { apiFetch } from "@/src/shared/api/client";
import type { BarometerPeriod, EtfBarometer, EtfBarometerView } from "@/src/entities/barometer/model";

export function getLatestEtfBarometer(): Promise<EtfBarometer> {
  return apiFetch<EtfBarometer>("/api/v1/barometer/etfs");
}

export function getEtfBarometer(period: BarometerPeriod, signal?: AbortSignal): Promise<EtfBarometerView> {
  return apiFetch<EtfBarometerView>(`/api/v1/barometer/etfs/periods/${period}`, { signal });
}

export function collectRealtimeEtfBarometer(): Promise<EtfBarometerView> {
  return apiFetch<EtfBarometerView>("/api/v1/barometer/etfs/realtime/collect", {
    method: "POST",
  });
}
