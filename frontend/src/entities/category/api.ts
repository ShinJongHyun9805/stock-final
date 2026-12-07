import { apiFetch } from "@/src/shared/api/client";
import type {
  EtfCategory,
  EtfCategoryCreateRequest,
  EtfCategoryUpdateRequest,
} from "@/src/entities/category/model";

export function getEtfCategories(includeInactive = false, signal?: AbortSignal): Promise<EtfCategory[]> {
  const query = includeInactive ? "?includeInactive=true" : "";
  return apiFetch<EtfCategory[]>(`/api/v1/etf-categories${query}`, { signal });
}

export function createEtfCategory(request: EtfCategoryCreateRequest): Promise<EtfCategory> {
  return apiFetch<EtfCategory>("/api/v1/etf-categories", {
    method: "POST",
    body: JSON.stringify(request),
  });
}

export function updateEtfCategory(id: number, request: EtfCategoryUpdateRequest): Promise<EtfCategory> {
  return apiFetch<EtfCategory>(`/api/v1/etf-categories/${id}`, {
    method: "PUT",
    body: JSON.stringify(request),
  });
}
