import {inject, Injectable, signal} from '@angular/core';
import {HttpClient, HttpHeaders, HttpParams} from '@angular/common/http';
import {finalize} from 'rxjs';
import {environment} from '../../../environments/environment';

export interface ChangeOverFilters {
  part_number: string;
  dias: number;
  linha_id?: string;
  tipo_linha?: string;
}

export interface ChangeOverPattern {
  cluster_id: number;
  codigo: string;
  representante_texto: string;
}

export type SemanticStatus =
  | 'totalmente_reconhecido'
  | 'parcialmente_novo'
  | 'tudo_novo';

export interface ChangeOverResponse {
  changeover_id: string;
  data: string;
  total_ocorrencias: number;
  padroes_identificados: ChangeOverPattern[];
  total_padroes_distintos: number;
  total_novas: number;
  taxa_reconhecimento: number;
  mape_global: number;
  status_semantico: SemanticStatus;
}

@Injectable({
  providedIn: 'root',
})
export class ChangeOversService {
  private readonly _http = inject(HttpClient);

  private readonly _baseUrl = environment.analyticsUrl;

  private readonly _headers = new HttpHeaders({
    'x-api-key': environment.analyticsToken,
  });

  public readonly isLoading = signal(false);
  public readonly hasError = signal(false);

  public getChangeOvers(filters: ChangeOverFilters) {
    this.isLoading.set(true);
    this.hasError.set(false);

    let params = new HttpParams()
      .set('part_number', filters.part_number)
      .set('dias', filters.dias);

    if (filters.linha_id) {
      params = params.set('linha_id', filters.linha_id);
    }

    if (filters.tipo_linha) {
      params = params.set('tipo_linha', filters.tipo_linha);
    }

    return this._http
      .get<ChangeOverResponse[]>(
        `${this._baseUrl}/analytics/changeovers`,
        {
          params,
          headers: this._headers,
        },
      )
      .pipe(
        finalize(() => {
          this.isLoading.set(false);
        }),
      );
  }
}
