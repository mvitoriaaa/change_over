export interface IBomCreateRequest {
  externalIdBom?: number;
  partNumber: string;
  boardRevision?: string;
  bomRevision?: string;
  createUser: string;
  groups?: string;
  uploadedAt?: string;
  file?: File;
}

export interface IBom {
  uploadedAt: string;
  createdAt: string;
  id: number;
  externalIdBom: number;
  partNumber: string;
  boardRevision: string;
  bomRevision: string;
  groups: string;
  version: string;
  fileExtension: string;
  fileName: string;
  lastModifiedAt: string;
  createdBy: string;
  lastModifiedBy: string;
}

export interface BomFilters {
  partNumbers?: string[];
  groups?: string[];
  startDate?: string;
  endDate?: string;
  keyword?: string,
}

export interface BomSortCriteria {
  property: string;
  direction: string;
}

export interface BomItemHistoryItem {
  id: number;
  revisionDate: string | null;
  revisionType: 'ADD' | 'MOD' | 'DEL';
  changedFields: { [key: string]: string };
  user?: string;
}

export interface PaginatedBomHistoryResponse {
  content: BomItemHistoryItem[];
  totalElements: number;
}

export interface BomTableResponse {
  content: IBom[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export interface IBomPartNumber {
  partNumber: string;
}
