export type CollectExecutionStatus = "PENDING" | "RUNNING" | "SUCCESS" | "PARTIAL_FAILED" | "FAILED";

export type CollectExecutionItemStatus = "PENDING" | "RUNNING" | "SUCCESS" | "PARTIAL_FAILED" | "FAILED";

export interface CollectExecutionStartResponse {
  executionId: number;
  toDate: string;
  candleCount: number;
  status: CollectExecutionStatus;
  totalCount: number;
  successCount: number;
  failedCount: number;
}

export interface CollectExecution {
  executionId: number;
  collectType: string;
  toDate: string;
  candleCount: number;
  status: CollectExecutionStatus;
  totalCount: number;
  successCount: number;
  failedCount: number;
  requestedAt: string;
  startedAt: string | null;
  finishedAt: string | null;
  errorMessage: string | null;
}

export interface CollectExecutionItem {
  itemId: number;
  executionId: number;
  etfId: number;
  ticker: string;
  provider: string;
  providerSymbol: string;
  toDate: string;
  candleCount: number;
  status: CollectExecutionItemStatus;
  savedPriceCount: number;
  updatedPriceCount: number;
  failedPriceCount: number;
  errorMessage: string | null;
  startedAt: string | null;
  finishedAt: string | null;
}
