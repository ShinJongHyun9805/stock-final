export interface EtfCategory {
  id: number;
  code: string;
  name: string;
  itemLabel: string;
  displayOrder: number;
  active: boolean;
}

export interface EtfCategoryCreateRequest {
  code: string;
  name: string;
  itemLabel: string;
  displayOrder: number;
}

export interface EtfCategoryUpdateRequest {
  code: string;
  name: string;
  itemLabel: string;
  displayOrder: number;
  active?: boolean;
}
