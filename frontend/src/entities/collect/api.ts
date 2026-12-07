import { apiFetch } from "@/src/shared/api/client";
import type {
  CollectExecution,
  CollectExecutionItem,
  CollectExecutionStartResponse,
} from "@/src/entities/collect/model";

export function startEtfPriceCollection(toDate?: string): Promise<CollectExecutionStartResponse> {
  const query = toDate ? `?toDate=${encodeURIComponent(toDate)}` : "";
  return apiFetch<CollectExecutionStartResponse>(`/api/v1/collect/etf-prices${query}`, {
    method: "POST",
  });
}

export function getCollectExecution(executionId: number): Promise<CollectExecution> {
  return apiFetch<CollectExecution>(`/api/v1/collect/executions/${executionId}`);
}

export function getCollectExecutionItems(executionId: number): Promise<CollectExecutionItem[]> {
  return apiFetch<CollectExecutionItem[]>(`/api/v1/collect/executions/${executionId}/items`);
}
