import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {lastValueFrom} from 'rxjs';
import {environment} from '../../../environments/environment';
import {
  IChecklistOccurrenceRequest,
  IChecklistOccurrenceResponse,
  IPageResponse,
} from '../../models/checklist-execution';

@Injectable({
  providedIn: 'root',
})
export class ChecklistOccurrenceService {
  private readonly _http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/checklist-occurrence`;

  public create(request: IChecklistOccurrenceRequest): Promise<IChecklistOccurrenceResponse> {
    return lastValueFrom(
      this._http.post<IChecklistOccurrenceResponse>(this.baseUrl, request)
    );
  }

  public getAllByChecklistOperationResultId(
    checklistOperationResultId: number,
    page = 0,
    size = 1000
  ): Promise<IPageResponse<IChecklistOccurrenceResponse>> {
    const params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sort', 'createdAt,asc');

    return lastValueFrom(
      this._http.get<IPageResponse<IChecklistOccurrenceResponse>>(
        `${this.baseUrl}/checklist-operation-result/${checklistOperationResultId}`,
        { params }
      )
    );
  }

  public countByChecklistOperationId(checklistOperationId: number): Promise<number> {
    return lastValueFrom(
      this._http.get<number>(`${this.baseUrl}/count/checklist-operation/${checklistOperationId}`)
    );
  }
}
