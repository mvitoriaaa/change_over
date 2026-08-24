import {Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';
import {ResourceCategory} from '../shared/enums/resource-category';

export interface RecursoResponse {
  id: number;
  description: string;
  category: ResourceCategory;
  enable: boolean;
  createdAt: string;
}

export interface RecursoRequest {
  description: string;
  category: ResourceCategory;
}

export interface RecursoPageResponse {
  content: RecursoResponse[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

@Injectable({providedIn: 'root'})
export class RecursoService {
  private readonly BASE_URL = `${environment.apiUrl}/register/resource`;

  constructor(private http: HttpClient) {}

  getAtivos(description: string, page: number, size: number): Observable<RecursoPageResponse> {
    const params = new HttpParams()
      .set('description', description)
      .set('page', page)
      .set('size', size);
    return this.http.get<RecursoPageResponse>(this.BASE_URL, {params});
  }

  getDesativados(description: string, page: number, size: number): Observable<RecursoPageResponse> {
    const params = new HttpParams()
      .set('description', description)
      .set('page', page)
      .set('size', size);
    return this.http.get<RecursoPageResponse>(`${this.BASE_URL}/disabled`, {params});
  }

  create(request: RecursoRequest): Observable<RecursoResponse> {
    return this.http.post<RecursoResponse>(this.BASE_URL, request);
  }

  update(id: number, request: RecursoRequest): Observable<RecursoResponse> {
    return this.http.put<RecursoResponse>(`${this.BASE_URL}/${id}`, request);
  }

  toggle(id: number): Observable<RecursoResponse> {
    return this.http.patch<RecursoResponse>(`${this.BASE_URL}/toggle-enable/${id}`, {});
  }
}
