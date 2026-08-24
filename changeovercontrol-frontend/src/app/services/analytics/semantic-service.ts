import {inject, Injectable, signal} from '@angular/core';
import {HttpClient, HttpHeaders, HttpParams} from '@angular/common/http';
import {finalize} from 'rxjs';
import {environment} from '../../../environments/environment';

export interface SemanticFilters {
  dias: number;
  linha_id?: string;
  part_number?: string;
  tipo_linha?: string;
}

export interface RecognitionByLine {
  linha_id: string;
  taxa: number;
}

export interface FrequencyByPn {
  part_number: string;
  total_ocorrencias: number;
}

export interface SemanticResponse {
  total_padroes: number;
  taxa_reconhecimento: number;
  total_novas: number;
  total_atividades_com_ocorrencias: number;
  reconhecimento_por_linha: RecognitionByLine[];
  frequencia_por_pn: FrequencyByPn[];
}

@Injectable({
  providedIn: 'root',
})
export class SemanticService {
  private readonly _http = inject(HttpClient);

  private readonly _baseUrl = environment.analyticsUrl;

  private readonly _headers = new HttpHeaders({
    'x-api-key': environment.analyticsToken,
  });

  public readonly isLoading = signal(false);
  public readonly hasError = signal(false);

  public getSemanticData(filters: SemanticFilters) {
    this.isLoading.set(true);
    this.hasError.set(false);

    let params = new HttpParams().set('dias', filters.dias);

    if (filters.linha_id) {
      params = params.set('linha_id', filters.linha_id);
    }

    if (filters.part_number) {
      params = params.set('part_number', filters.part_number);
    }

    if (filters.tipo_linha) {
      params = params.set('tipo_linha', filters.tipo_linha);
    }

    return this._http
      .get<SemanticResponse>(
        `${this._baseUrl}/analytics/semantico`,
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
