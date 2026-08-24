import {inject, Injectable, signal} from '@angular/core';
import {HttpClient, HttpHeaders, HttpParams} from '@angular/common/http';
import {finalize} from 'rxjs';
import {environment} from '../../../environments/environment';

export interface TendencyFilters {
  meses: number;
  linha_id?: string;
  part_number?: string;
  tipo_linha?: string;
}

export interface TendencyResponse {
  mes: string;
  reconhecidas: number;
  novas: number;
}

@Injectable({
  providedIn: 'root',
})
export class TendencyService {
  private readonly _http = inject(HttpClient);

  private readonly _baseUrl = environment.analyticsUrl;

  private readonly _headers = new HttpHeaders({
    'x-api-key': environment.analyticsToken,
  });

  public readonly isLoading = signal(false);
  public readonly hasError = signal(false);

  public getTendency(filters: TendencyFilters) {
    this.isLoading.set(true);
    this.hasError.set(false);

    let params = new HttpParams().set('meses', filters.meses);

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
      .get<TendencyResponse[]>(
        `${this._baseUrl}/analytics/tendencia`,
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
