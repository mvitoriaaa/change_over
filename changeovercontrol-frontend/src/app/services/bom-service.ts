import {Injectable, signal} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {catchError, finalize, map} from 'rxjs/operators';
import {environment} from '../../environments/environment';
import {
  BomFilters,
  BomItemHistoryItem,
  BomSortCriteria,
  BomTableResponse,
  IBom,
  IBomCreateRequest,
  IBomPartNumber,
  PaginatedBomHistoryResponse
} from '../models/BillOfMaterials';
import {TableData} from '../components/app-table/app-table.component';

@Injectable({
  providedIn: 'root'
})
export class BomService {
  private readonly API_BASE_URL = `${environment.apiUrl}/boms`;

  public readonly loading = signal(false);

  constructor(private http: HttpClient) {}

  createBom(request: IBomCreateRequest): Observable<IBom> {
    const formData = new FormData();
    if (request.externalIdBom != null) formData.append('externalIdBom', request.externalIdBom.toString());
    formData.append('partNumber', request.partNumber);
    if (request.boardRevision) formData.append('boardRevision', request.boardRevision);
    if (request.bomRevision) formData.append('bomRevision', request.bomRevision);
    formData.append('createUser', request.createUser);
    if (request.groups) formData.append('groups', request.groups);
    const uploadedAt = request.uploadedAt ?? new Date().toISOString().slice(0, 19);
    formData.append('uploadedAt', uploadedAt);
    if (request.file) formData.append('file', request.file);
    return this.http.post<IBom>(`${this.API_BASE_URL}/upload`, formData);
  }

  getBoms(
    page: number,
    size: number,
    filters: BomFilters = {},
    tab: 'atuais' | 'historico' = 'historico',
    sort: BomSortCriteria[] = []
  ): Observable<{ tableData: any[]; totalElements: number }> {
    this.loading.set(true);

    const CURRENT_BOMS_URL = `${this.API_BASE_URL}/current`;

    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    // Apply filters
    if (filters.partNumbers?.length) {
      filters.partNumbers.forEach(partNumber => {
        params = params.append('partNumbers', partNumber);
      });
    }

    if (filters.groups?.length) {
      filters.groups.forEach(group => {
        params = params.append('groups', group);
      });
    }

    if (filters.startDate) {
      params = params.set('startDate', filters.startDate);
    }

    if (filters.endDate) {
      params = params.set('endDate', filters.endDate);
    }

    if (filters.keyword) {
      params = params.set('keyword', filters.keyword);
    }


    // Apply sort - default to uploadedAt desc (most recent first)
    if (sort.length > 0) {
      sort.forEach(s => {
        params = params.append('sort', `${s.property},${s.direction}`);
      });
    } else {
      params = params.append('sort', 'uploadedAt,desc');
    }

    return this.http.get<BomTableResponse>(CURRENT_BOMS_URL, { params })
      .pipe(
        map(response => ({
          tableData: this.transformBomDataForTable(response.content || []),
          totalElements: response.totalElements || 0,
        })),
        catchError(error => {
          console.error('Erro ao buscar BOMs:', error);
          throw error;
        }),
        finalize(() => this.loading.set(false))
      );
  }

  getBomHistory(bomId: number): Observable<BomItemHistoryItem[]> {
    let url = `${this.API_BASE_URL}/version-history/${bomId}`;

    const params = new HttpParams()
      .set('sort', 'revisionDate,desc')
      .set('size', '3');

    return this.http.get<PaginatedBomHistoryResponse>(url, {params})
      .pipe(
        map(response => response.content)
      );
  }

  getPartNumbers(): Observable<IBomPartNumber[]> {
    let url = `${this.API_BASE_URL}/part-numbers`;

    return this.http.get<IBomPartNumber[]>(url);
  }

  downloadBomFile(bomId: number): Observable<Blob> {
    return this.http.get(`${this.API_BASE_URL}/${bomId}/download`, {
      responseType: 'blob'
    }).pipe(
      catchError(error => {
        console.error('Erro ao baixar arquivo BOM:', error);
        throw error;
      })
    );
  }

  getPartNumbersAutocomplete(query?: string): Observable<string[]> {
    let params = new HttpParams();
    if (query) {
      params = params.set('query', query);
    }

    return this.http.get<string[]>(`${this.API_BASE_URL}/part-numbers/autocomplete`, { params })
      .pipe(
        catchError(error => {
          console.error('Erro ao buscar part numbers:', error);
          throw error;
        })
      );
  }

  getDistinctGroups(): Observable<string[]> {
    return this.http.get<string[]>(`${this.API_BASE_URL}/groups/distinct`)
      .pipe(
        catchError(error => {
          console.error('Erro ao buscar grupos:', error);
          throw error;
        })
      );
  }

  private transformBomDataForTable(bomItems: IBom[]): any[] {
    return bomItems.map(item => ({
      id: item.id,
      partNumber: item.partNumber,
      grupo: item.groups || '-',
      dataCarregamento: item.createdAt,
      versao: item.version,
      boardRevision: item.boardRevision,
      bomRevision: item.bomRevision,
      fileName: item.fileName,
      fileExtension: item.fileExtension,
      externalIdBom: item.externalIdBom,
      createdBy: item.createdBy,
      lastModifiedBy: item.lastModifiedBy,
      lastModifiedAt: item.lastModifiedAt,
      status: 'ATIVO',
      actions: [
        { type: 'history', icon: 'history', tooltip: 'Visualizar histórico' },
        { type: 'file', icon: 'description', tooltip: 'Visualizar arquivo' }
      ]
    }));
  }

  public modelToTabeData(item: IBom): TableData {
    return this.transformBomDataForTable([item])[0]
  }
}
