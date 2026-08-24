import {Injectable, signal} from '@angular/core';
import {environment} from '../../../environments/environment';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {catchError, finalize, map} from 'rxjs/operators';
import {User} from '../user-service';

export interface ChecklistHistoryItem {
  id: number;
  revisionDate: string;
  revisionType: string;
  user: string;
  register: string;
  sourceOfChange: string;
  changedFields: { before: Record<string, unknown> | null; now: Record<string, unknown> | null };
  message: string | null;
}

export interface ChecklistObservationRequest {
  observation: string;
}

export interface ChecklistObservationResponse {
  id: number;
  observation: string;
  updatedAt?: string;
}

export interface ChecklistItemCommentRequest {
  comment: string;
}

export interface ChecklistItemCommentResponse {
  id: number;
  comment: string;
  createdBy: string;
  createdByName: string;
  createdAt: string;
}

export interface LineSmt {
  id: number;
  name: string;
  description: string;
  type: string;
}

export interface ValidateChecklist {
  idChecklist: number;
  status: string;
  comment: string;
}

export interface Department {
  id: number;
  name: string;
  description: string;
  createdBy: string;
}

export interface Post {
  id: number;
  name: string;
  description: string;
  createdBy: string;
}

export interface TemporaryUser {
  fullName: string | null;
  corporatePhoneNumber: string | null;
  registrationNumber: string;
  corporateEmail: string | null;
  departments: any | null;
}

export interface TemporaryRegistration {
  id: number;
  user: TemporaryUser;
  createdAt: string | null;
  createdBy: string | null;
  updatedAt: string | null;
  updatedBy: string | null;
}

export interface AbsenceSign {
  startDate: number[]; // [2026, 5, 5]
  endDate: number[];   // [2026, 5, 8]
  id: number;
  createdAt: string;
  createdBy: string;
  updatedAt: string | null;
  updatedBy: string | null;
  temporaryRegistrations: TemporaryRegistration[];
}


export interface UserApprovalChecklist {
  name: string;
  observation: string;
  status: string;
  validateAt: string,
  responsibility: 'APPROVE' | 'OBSERVER',
  userRegistration: string,
  absenceSigns: AbsenceSign[],
}

export interface ApprovalFlow {
  id: number;
  title: string;
  sequential: boolean;
  useTo: string;
  enabled: boolean;
  sendWhatsapp: boolean;
  sendEmail: boolean;
  whatsappGroupId: number | null;

  createdAt: string;
  createdBy: string;
  updatedAt: string;
  updatedBy: string;

  registration: ApprovalFlowStep[];
}

export interface ApprovalFlowStep {
  id: number;
  position: number;
  responsibility: string; // ideal transformar em enum depois
  delayMinutes: number;
  absenceSigns: any[]; // ajustar se souber o formato
  user: User;
}

// export interface ApprovalFlow {
//   title?: string;
//   post?: string;
//   responsibility?: string;
//   idRegister?: string;
//   id?: number;
// }

export interface ChecklistTableResponse {
  content: ChecklistItem[];
  pageable: Pageable;
  last: boolean;
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  sort: PageableSort;
  numberOfElements: number;
  first: boolean;
  empty: boolean;
}

export interface ApprovedChecklistResponse {
  id: number;
  productName: string | null;
  templateName: string;
  status: string;
  enable: boolean;
  createdBy: string;
  dataAbertura: string;
  duplicate: boolean;
  observation: string;
  totalTime: string;
}


export interface ChecklistItemInput {
  id?: number;
  postId: number;
  position: number;
  departmentId: number;
  description: string;
  activityTime: string;
  createdBy?: string;
}

export interface DragDropItem {
  id?: number;
  id_item?: number;
  postId: string | number;
  postName: string;
  departmentId: string | number;
  departmentName: string;
  description: string;
  activityTime: number;
  position: number;
}


export interface ChecklistPayload {
  id?: number;
  templateName: string;
  totalTime: string;
  status: string;
  enable: boolean;
  observation: string;
}

export interface ChecklistItem {
  id: number;
  productName: string;
  templateName: string;
  isDefaultTemplate: boolean;
  startDate: string;
  endDate: string;
  status: string;
  createdBy: string;
  dataAbertura: string;
  totalTime: string;
  duplicate: boolean;
  enable: boolean
  observation: string
  activityTime: string;
}

export interface PageableSort {
  empty: boolean;
  sorted: boolean;
  unsorted: boolean;
}

export interface Pageable {
  pageNumber: number;
  pageSize: number;
  sort: PageableSort;
  offset: number;
  paged: boolean;
  unpaged: boolean;
}

export interface PartNumber {
  partNumber: string;
}

export interface ChecklistSortCriteria {
  property: string;
  direction: 'asc' | 'desc';
}

export interface ChecklistDetails {
  id: number;
  productName: string | null;
  templateName: string;
  startDate: string | null;
  endDate: string | null;
  status: boolean
  enable: boolean;
  createdBy: string;
  uploadedAt: string;
  totalTime: string;
  observation: string;
  savedAt: string;
  duplicate: boolean;
  approvalFlows: {
    id?: number
    title: string;
    createdBy: string;
  };
  itens: {
    id: number;
    position: number;
    description: string;
    activityTime: string;
    postName: string;
    departmentName: string;
  }[];
}

export interface ChecklistApprovalResponse {
  id: number;
  approvalFlows: {
    id: number;
    title: string;
    createdBy: string;
  };
  itens: {
    id: number;
    description: string;
    position: number;
    activityTime: string;
    postName: string;
    departmentName: string;
  }[];
  templateName: string;
  startDate: string | null;
  endDate: string | null;
  status: string;
  createdBy: string;
  uploadedAt: string;
  totalTime: string;
  enable: boolean;
  savedAt: string;
  observation: string;
}


export interface ChecklistFilters {
  templateNames?: string[];
  status?: string[];
  enable?: boolean
}

export interface ChecklistItemCreate {
  checklistId: number;
  position: number;
  postId: number;
  departmentId: number;
  description: string;
  activityTime: string;
}

export interface ChecklistItemResponse {
  id: number;
  checklistId: number;
  position: number;
  postId: number;
  departmentId: number;
  description: string;
  activityTime: string;
}

export interface ChecklistItemUpdate {
  id: number;
  checklistId: number;
  position: number;
  postId: number;
  departmentId: number;
  description: string;
  activityTime: string;
}

export interface ChecklistResponseDTO {
  id: number;
  productName: string | null;
  templateName: string;
  startDate: string | null;
  endDate: string | null;
  status: string;
  enable: boolean;
  createdBy: string;
  uploadedAt: string;
  observation: string;
  totalTime: string;
}


@Injectable({
  providedIn: 'root'
})
export class ChecklistService {

  private readonly API_BASE_URL = `${environment.apiUrl}/checklist`;
  private readonly API_BASE_URL_BOM_PART_NUMBERS = `${environment.apiUrl}/boms/part-numbers`;
  private readonly API_BASE_APPROVALS_USERS = `${environment.apiUrl}/approvals-users`

  public readonly loading = signal(false);

  constructor(private http: HttpClient) {
  }

  getChecklists(
    page: number,
    size: number = 20,
    sort?: ChecklistSortCriteria
  ): Observable<{ tableData: any[]; totalElements: number }> {
    this.loading.set(true);

    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (sort) {
      params = params.append('sort', `${sort.property},${sort.direction}`);
    }

    return this.http.get<ChecklistTableResponse>(this.API_BASE_URL, {params})
      .pipe(
        map(response => ({
          tableData: this.transformChecklistDataForTable(response.content),
          totalElements: response.totalElements
        })),
        catchError(error => {
          console.error('Erro ao buscar Checklists:', error);
          throw error;
        }),
        finalize(() => {
          this.loading.set(false);
        })
      );
  }

  private transformChecklistDataForTable(items: ChecklistItem[]): any[] {
    return items.map(item => ({
      id: item.id,
      productName: item.productName,
      templateName: item.templateName,
      isDefaultTemplate: item.isDefaultTemplate,
      startDate: item.startDate,
      endDate: item.endDate,
      status: item.status,
      createdBy: item.createdBy,
      dataAbertura: item.dataAbertura,
      totalTime: item.totalTime,
      enable: item.enable,
      observation: item.observation,
      actions: [
        {type: 'edit', icon: 'edit', tooltip: 'Editar checklist'},
        {type: 'delete', icon: 'delete', tooltip: 'Excluir checklist'}
      ]
    }));
  }

  duplicateChecklist(id: number) {
    return this.http.post<any>(`${this.API_BASE_URL}/duplicate/${id}`, {});
  }

  updateChecklistStatus(id: number, enable: boolean): Observable<void> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/status/${id}?enable=${enable}`;
    return this.http.put<void>(url, {}).pipe(
      catchError(error => {
        console.error(`[ERRO] Falha ao atualizar status do checklist (ID: ${id}):`, error);
        throw error;
      }),
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  getFilteredInactiveChecklists(
    filters: ChecklistFilters,
    page: number,
    size: number = 10,
    sortDirection: 'asc' | 'desc' = 'asc'
  ): Observable<{ tableData: any[]; totalElements: number }> {
    this.loading.set(true);

    // Construção de query params dinamicamente
    let httpParams = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())
      .set('sort', sortDirection.toUpperCase());

    // Adicionando os filtros aos parâmetros da URL
    if (filters.templateNames?.length) {
      httpParams = httpParams.append('templateNames', filters.templateNames.join(','));
    }
    if (filters.status?.length) {
      httpParams = httpParams.append('status', filters.status.join(','));
    }
    if (filters.enable !== undefined) {
      httpParams = httpParams.append('enable', filters.enable.toString());
    }

    return this.http
      .get<ChecklistTableResponse>(`${this.API_BASE_URL}/filter`, {params: httpParams})
      .pipe(
        map((response) => ({
          tableData: this.transformChecklistDataForTable(response.content),
          totalElements: response.totalElements,
        })),
        catchError((error) => {
          console.error('Erro ao buscar Checklists filtrados:', error);
          throw error;
        }),
        finalize(() => this.loading.set(false))
      );
  }

  getFilteredActivateChecklists(
    filters: ChecklistFilters,
    page: number,
    size: number = 10,
    sortDirection: 'asc' | 'desc' = 'asc'
  ): Observable<{ tableData: any[]; totalElements: number }> {
    this.loading.set(true);

    let httpParams = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())
      .set('sort', sortDirection.toUpperCase());

    if (filters.templateNames?.length) {
      httpParams = httpParams.append('templateNames', filters.templateNames.join(','));
    }
    if (filters.status?.length) {
      httpParams = httpParams.append('status', filters.status.join(','));
    }
    // Active checklists sempre with enable true
    httpParams = httpParams.set('enable', 'true');

    return this.http
      .get<ChecklistTableResponse>(`${this.API_BASE_URL}/filter`, {params: httpParams})
      .pipe(
        map((response) => ({
          tableData: this.transformChecklistDataForTable(response.content),
          totalElements: response.totalElements,
        })),
        catchError((error) => {
          console.error('Erro ao buscar Checklists filtrados:', error);
          throw error;
        }),
        finalize(() => this.loading.set(false))
      );
  }


  getAllPosts(): Observable<Post[]> {
    this.loading.set(true);

    const url = `${this.API_BASE_URL}/posts`;
    return this.http.get<Post[]>(url).pipe(
      catchError((error) => {
        console.error('Erro ao obter todos os postos:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  getApprovedChecklists(): Observable<ApprovedChecklistResponse[]> {
    this.loading.set(true);

    return this.http.get<ApprovedChecklistResponse[]>(`${this.API_BASE_URL}/approved-templates`)
      .pipe(
        catchError((error) => {
          console.error('Erro ao obter versões do checklist:', error);
          throw error;
        }),
        finalize(() => this.loading.set(false))
      );
  }


  getAllDepartments(): Observable<Department[]> {
    this.loading.set(true);

    const url = `${this.API_BASE_URL}/departments`;
    return this.http.get<Department[]>(url).pipe(
      catchError((error) => {
        console.error('Erro ao obter todos os departamentos:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  getAllApprovals(
    onlyWithRegistrations: boolean = false,
    useTo?: 'CHECKLIST' | 'AUTO_SCALE' | 'FAI' | 'CHANGE_OVER_REPORT',
    onlyEnabled: boolean = false
  ): Observable<ApprovalFlow[]> {
    this.loading.set(true);

    let url = `${environment.apiUrl}/register/approvalFlow`;

    const params: string[] = [];
    if (onlyWithRegistrations) {
      params.push('onlyWithRegistrations=true');
    }
    if (useTo) {
      params.push(`useTo=${useTo}`);
    }
    if (onlyEnabled) {
      params.push('onlyEnabled=true');
    }

    if (params.length > 0) {
      url = `${url}?${params.join('&')}`;
    }

    return this.http.get<ApprovalFlow[]>(url).pipe(
      catchError((error) => {
        console.error('Erro ao obter fluxo de aprovações:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  getAllPartNumbers(): Observable<PartNumber[]> {
    // this.loading.set(true);
    const url = this.API_BASE_URL_BOM_PART_NUMBERS;
    return this.http.get<PartNumber[]>(url).pipe(
      catchError((error) => {
        console.error('Erro ao obter todos os Part Numbers:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  getAllUserApprovals(idChecklist: number | undefined): Observable<UserApprovalChecklist[]> {
    const url = `${this.API_BASE_APPROVALS_USERS}/${idChecklist}`;

    return this.http.get<UserApprovalChecklist[]>(url).pipe(
      catchError((error) => {
        console.error('Erro ao obter usuarios do fluxo de aprovação:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  getChecklistById(id: number): Observable<ChecklistDetails> {
    const url = `${this.API_BASE_URL}/${id}`;
    return this.http.get<ChecklistDetails>(url).pipe(
      map((response: any) => ({
        ...response,
        lineSmtName: response.lineSmtName || '',
      })),
      catchError((error) => {
        console.error('Erro ao obter Checklist pelo ID:', error);
        throw error;
      })
    );
  }

  updateChecklist(id: number, checklistDetails: ChecklistDetails): Observable<any> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/${id}`;

    return this.http.put<any>(url, checklistDetails).pipe(
      catchError(error => {
        console.error('Erro ao atualizar Checklist:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  updateAndSendChecklist(id: number, checklistDetails: ChecklistDetails): Observable<any> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/send/${id}`;

    return this.http.put<any>(url, checklistDetails).pipe(
      catchError(error => {
        console.error('Erro ao atualizar Checklist:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  createChecklistWithItems(data: {
    checklist: ChecklistPayload;
    itensChecklist?: ChecklistItemInput[]
  }): Observable<any> {
    const url = `${this.API_BASE_URL}`;
    return this.http.post<any>(url, data);
  }

  validateChecklist(validateChecklist: ValidateChecklist): Observable<any> {
    const url = `${this.API_BASE_URL}/approve`;
    return this.http.post<any>(url, validateChecklist);
  }

  createChecklistItem(itemData: ChecklistItemCreate): Observable<ChecklistItemResponse> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/itens`;

    return this.http.post<ChecklistItemResponse>(url, itemData).pipe(
      catchError(error => {
        console.error('Erro ao criar item do checklist:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  updateChecklistItem(itemData: ChecklistItemUpdate): Observable<ChecklistItemResponse> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/itens`;

    return this.http.put<ChecklistItemResponse>(url, itemData).pipe(
      catchError(error => {
        console.error('Erro ao atualizar item do checklist:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  deleteChecklistItem(itemId: number): Observable<void> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/itens/${itemId}`;

    return this.http.delete<void>(url).pipe(
      catchError(error => {
        console.error('Erro ao excluir item do checklist:', error);
        throw error;
      }),
      finalize(() => this.loading.set(false))
    );
  }

  reject(reprovarDTO: any): Observable<ChecklistResponseDTO> {
    this.loading.set(true);
    const url = `${this.API_BASE_APPROVALS_USERS}/reject`;

    return this.http.post<ChecklistResponseDTO>(url, reprovarDTO).pipe(
      catchError(error => {
        throw error;
      }),
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  approval(id: any): Observable<ChecklistResponseDTO> {
    this.loading.set(true);
    const now = new Date();
    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');

    const currentDate = `${year}-${month}-${day}`;

    const url = `${this.API_BASE_APPROVALS_USERS}/approve/${id}`;
    let params = new HttpParams().set('currentDate', currentDate);

    return this.http.patch<ChecklistResponseDTO>(url, {}, {params}).pipe(
      catchError(error => {
        throw error;
      }),
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  pending(id: any): Observable<ChecklistResponseDTO> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/pending/${id}`;

    return this.http.patch<ChecklistResponseDTO>(url, {}).pipe(
      catchError(error => {
        throw error;
      }),
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  changeChecklistStatus(id: number, status: string): Observable<ChecklistResponseDTO> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/${id}/status`;

    let params = new HttpParams().set('status', status);

    return this.http.patch<ChecklistResponseDTO>(url, {}, {params}).pipe(
      catchError(error => {
        console.error(`[ERRO] Falha ao alterar status do checklist (ID: ${id}):`, error);
        throw error;
      }),
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  approveChecklist(checklistId: number, approvalFlowId: number): Observable<ChecklistApprovalResponse> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/${checklistId}/approval/${approvalFlowId}`;

    return this.http.put<ChecklistApprovalResponse>(url, {}).pipe(
      catchError(error => {
        console.error(`[ERRO] Falha ao aprovar checklist (ID: ${checklistId}):`, error);
        throw error;
      }),
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  updateChecklistObservation(checklistId: number, observation: string): Observable<ChecklistObservationResponse> {
    this.loading.set(true);
    const url = `${this.API_BASE_URL}/${checklistId}/observation`;

    const requestBody: ChecklistObservationRequest = {
      observation: observation
    };

    return this.http.patch<ChecklistObservationResponse>(url, requestBody).pipe(
      catchError(error => {
        console.error(`[ERRO] Falha ao atualizar observação do checklist (ID: ${checklistId}):`, error);
        throw error;
      }),
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  updateChecklistTemplateName(payload: {
    checklistId: number;
    templateName: string;
  }): Observable<any> {
    const url = `${this.API_BASE_URL}/template-name`;
    return this.http.put<any>(url, payload).pipe(
      catchError(error => {
        console.error('Erro ao atualizar templateName do Checklist:', error);
        throw error;
      })
    );
  }

  addChecklistItemComment(checklistItemId: number, comment: string): Observable<ChecklistItemCommentResponse> {
    const url = `${this.API_BASE_URL}/itens/comments/${checklistItemId}`;
    return this.http.post<ChecklistItemCommentResponse>(url, {comment}).pipe(
      catchError(error => {
        console.error(`[ERRO] Falha ao adicionar comentário no item (ID: ${checklistItemId}):`, error);
        throw error;
      })
    );
  }

  getChecklistItemComments(checklistItemId: number): Observable<ChecklistItemCommentResponse[]> {
    const url = `${this.API_BASE_URL}/itens/comments/${checklistItemId}`;
    return this.http.get<ChecklistItemCommentResponse[]>(url).pipe(
      catchError(error => {
        console.error(`[ERRO] Falha ao buscar comentários do item (ID: ${checklistItemId}):`, error);
        throw error;
      })
    );
  }

  deleteChecklistItemComment(commentId: number): Observable<void> {
    const url = `${this.API_BASE_URL}/itens/comments/${commentId}`;
    return this.http.delete<void>(url).pipe(
      catchError(error => {
        console.error(`[ERRO] Falha ao excluir comentário (ID: ${commentId}):`, error);
        throw error;
      })
    );
  }

  deleteCommentsByChecklistItem(checklistItemId: number): Observable<void> {
    const url = `${this.API_BASE_URL}/itens/comments/item/${checklistItemId}`;
    return this.http.delete<void>(url).pipe(
      catchError(error => {
        console.error(`[ERRO] Falha ao excluir comentários do item (ID: ${checklistItemId}):`, error);
        throw error;
      })
    );
  }

  getChecklistHistory(
    id: number,
    page: number,
    size: number,
    sort: string,
    startDate?: string,
    endDate?: string
  ): Observable<{ content: ChecklistHistoryItem[]; totalElements: number }> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sort', sort);
    if (startDate) params = params.set('startDate', startDate);
    if (endDate) params = params.set('endDate', endDate);
    return this.http
      .get<{ content: ChecklistHistoryItem[]; totalElements: number }>(
        `${this.API_BASE_URL}/history/${id}`,
        {params}
      )
      .pipe(
        catchError(error => {
          console.error(`[ERRO] Falha ao buscar histórico do checklist (ID: ${id}):`, error);
          throw error;
        })
      );
  }
}
