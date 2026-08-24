import {inject, Injectable, signal} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';
import {finalize} from 'rxjs';
import {environment} from '../../../environments/environment';

export interface RecognizeRequest {
  problema_texto: string;
  part_number: string;
  linha_id: string;
  tipo_linha: string;
}

export interface RecognizedResponse {
  reconhecido: true;
  confianca_pct: number;
  cluster_id: number;
  codigo: string;
  representante_texto: string;
  total_ocorrencias_historicas: number;
  total_atividades_afetadas: number;
}

export interface NotRecognizedResponse {
  reconhecido: false;
  motivo: string;
}

export type RecognizeResponse =
  | RecognizedResponse
  | NotRecognizedResponse;

@Injectable({
  providedIn: 'root',
})
export class RecognizeService {
  private readonly _http = inject(HttpClient);

  private readonly _baseUrl = environment.analyticsUrl;

  private readonly _headers = new HttpHeaders({
    'x-api-key': environment.analyticsToken,
  });

  public readonly isLoading = signal(false);
  public readonly hasError = signal(false);

  public recognize(data: RecognizeRequest) {
    this.isLoading.set(true);
    this.hasError.set(false);

    return this._http
      .post<RecognizeResponse>(
        `${this._baseUrl}/ocorrencias/reconhecer`,
        data,
        {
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
