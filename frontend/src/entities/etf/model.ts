export interface Etf {
  id: number;
  categoryId: number;
  categoryCode: string;
  categoryName: string;
  ticker: string;
  name: string;
  provider: string;
  providerSymbol: string;
  displayOrder: number;
  active: boolean;
}

export interface EtfCreateRequest {
  categoryId: number;
  ticker: string;
  name: string;
  provider: string;
  displayOrder: number;
}

export interface EtfDisplayOrderUpdateRequest {
  displayOrder: number;
}

export interface EtfDisplayInfoUpdateRequest {
  name: string;
  displayOrder: number;
  active?: boolean;
}

export interface EtfMutationResponse {
  id: number;
  categoryId: number;
  ticker: string;
  name: string;
  provider: string;
  providerSymbol: string;
  displayOrder: number;
  active: boolean;
}
