import { apiFetch } from "@/src/shared/api/client";
import type {
  Etf,
  EtfCreateRequest,
  EtfDisplayInfoUpdateRequest,
  EtfDisplayOrderUpdateRequest,
  EtfMutationResponse,
} from "@/src/entities/etf/model";

export function getEtfs(includeInactive = false, signal?: AbortSignal): Promise<Etf[]> {
  const query = includeInactive ? "?includeInactive=true" : "";
  return apiFetch<Etf[]>(`/api/v1/etfs${query}`, { signal });
}

export function createEtf(request: EtfCreateRequest): Promise<EtfMutationResponse> {
  return apiFetch<EtfMutationResponse>("/api/v1/etfs", {
    method: "POST",
    body: JSON.stringify(request),
  });
}

export function updateEtfDisplayOrder(
  id: number,
  request: EtfDisplayOrderUpdateRequest,
): Promise<EtfMutationResponse> {
  return apiFetch<EtfMutationResponse>(`/api/v1/etfs/${id}/display-order`, {
    method: "PATCH",
    body: JSON.stringify(request),
  });
}

export function updateEtfDisplayInfo(
  id: number,
  request: EtfDisplayInfoUpdateRequest,
): Promise<EtfMutationResponse> {
  return apiFetch<EtfMutationResponse>(`/api/v1/etfs/${id}/display-info`, {
    method: "PATCH",
    body: JSON.stringify(request),
  });
}
