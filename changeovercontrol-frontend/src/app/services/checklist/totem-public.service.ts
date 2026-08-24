import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {lastValueFrom, Observable} from 'rxjs';
import {map} from 'rxjs/operators';
import {environment} from '../../../environments/environment';
import {ChecklistCardData, dataManaus} from './checklist-execution-service';
import {IChecklistExecution, IChecklistOccurrenceResponse} from '../../models/checklist-execution';
import {
  ChecklistOccurrenceLiveFilterOptions,
  ChecklistOccurrenceLiveFilters,
  ChecklistOccurrenceLiveSection,
} from '../checklist-occurrence-live.service';

@Injectable({providedIn: 'root'})
export class TotemPublicService {
  private readonly http = inject(HttpClient);

  getInExecution(): Observable<ChecklistCardData[]> {
    return this.http.get<any[]>(`${environment.apiUrl}/totem/checklist-operation/in-execution`).pipe(
      map(operations =>
        operations
          .map(op => this.mapToCardData(op))
          .sort((a, b) => a.lineName.localeCompare(b.lineName))
      )
    );
  }

  getChecklistOperationById(id: number): Promise<IChecklistExecution> {
    return lastValueFrom(
      this.http.get<IChecklistExecution>(`${environment.apiUrl}/totem/checklist-operation/${id}`)
    );
  }

  getPartNumbers(): Observable<any[]> {
    return this.http.get<any[]>(`${environment.apiUrl}/totem/work-orders/part-numbers`);
  }

  getSmtLines(): Observable<any[]> {
    return this.http.get<any[]>(`${environment.apiUrl}/totem/work-orders/smt-lines`);
  }

  countOccurrences(checklistOperationId: number): Promise<number> {
    return lastValueFrom(
      this.http.get<number>(`${environment.apiUrl}/totem/checklist-occurrence/count/${checklistOperationId}`)
    );
  }

  getOccurrencesByResultId(resultId: number): Promise<{content: IChecklistOccurrenceResponse[]}> {
    return lastValueFrom(
      this.http.get<{content: IChecklistOccurrenceResponse[]}>(`${environment.apiUrl}/totem/checklist-occurrence/result/${resultId}`)
    );
  }

  getOccurrencesByOperationId(operationId: number): Promise<IChecklistOccurrenceResponse[]> {
    return lastValueFrom(
      this.http.get<IChecklistOccurrenceResponse[]>(`${environment.apiUrl}/totem/checklist-occurrence/operation/${operationId}`)
    );
  }

  getLiveSections(filters: ChecklistOccurrenceLiveFilters, groupBy: string = 'DEPARTMENT'): Observable<ChecklistOccurrenceLiveSection[]> {
    let params = new HttpParams().set('groupBy', groupBy);
    filters.woSapNumbers?.forEach(v => (params = params.append('woSapNumbers', v)));
    filters.smtLines?.forEach(v => (params = params.append('smtLines', v)));
    filters.partNumbers?.forEach(v => (params = params.append('partNumbers', v)));
    return this.http.get<ChecklistOccurrenceLiveSection[]>(`${environment.apiUrl}/totem/checklist-occurrence/live/sections`, {params});
  }

  getLiveFilterOptions(): Observable<ChecklistOccurrenceLiveFilterOptions> {
    return this.http.get<ChecklistOccurrenceLiveFilterOptions>(`${environment.apiUrl}/totem/checklist-occurrence/live/filter-options`);
  }

  private mapToCardData(operation: any): ChecklistCardData {
    const workOrder = operation.workOrder || {};
    const checklist = operation.checklist || {};
    const completedItems = operation.completedItems || 0;
    const totalItems = operation.totalItems || 0;
    const isFinished = operation.status === 'FINISHED' ||
      operation.status === 'COMPLETED' ||
      (totalItems > 0 && completedItems === totalItems);

    const startTime = new Date(operation.startTime);
    const endTime = operation.endTime ? new Date(operation.endTime) : dataManaus();
    const elapsedMs = endTime.getTime() - startTime.getTime();
    const elapsedTime = this.formatDuration(elapsedMs);
    const estimatedTime = this.formatEstimatedTime(checklist.totalTime);
    const elapsedPercentage = this.calculateProgress(checklist.totalTime, operation.startTime, operation.endTime);

    let status: string;
    if (isFinished || operation.status === 'APPROVED') {
      status = 'FINISHED';
    } else if (this.isLate(startTime, checklist.totalTime)) {
      status = 'LATE';
    } else {
      status = 'IN_PROGRESS';
    }

    return {
      id: operation.id,
      woNumber: `${workOrder.woNumber || workOrder.woSapNumber}`,
      lineName: workOrder.smtLine || 'N/A',
      woSap: workOrder.woSapNumber || 'N/A',
      partNumber: workOrder.partNumber || 'N/A',
      stage: isFinished ? ['Atividades concluídas'] : (operation.step || []),
      itemsFilled: completedItems,
      completedItems,
      totalItems,
      status,
      estimatedTime,
      elapsedTime,
      elapsedPercentage,
      priority: workOrder.priority || 0,
      startTime: operation.startTime,
      occurrencesCount: operation.occurrencesCount || 0
    };
  }

  private formatDuration(ms: number): string {
    const hours = Math.floor(ms / (1000 * 60 * 60));
    const minutes = Math.floor((ms % (1000 * 60 * 60)) / (1000 * 60));
    return `${hours}h${minutes.toString().padStart(2, '0')}`;
  }

  private formatEstimatedTime(timeString: string): string {
    if (!timeString) return '0h';
    try {
      const timeParts = timeString.split(':');
      const hours = parseInt(timeParts[0]) || 0;
      const minutes = parseInt(timeParts[1]) || 0;
      return minutes === 0 ? `${hours}h` : `${hours}h${minutes.toString().padStart(2, '0')}`;
    } catch {
      return '0h';
    }
  }

  private calculateProgress(totalTime: string, startDate: string, endDate?: string): number {
    if (!totalTime || !startDate) return 0;
    try {
      const [h, m] = totalTime.split(':').map(Number);
      const estimatedMs = (h * 60 + m) * 60 * 1000;
      const currentTime = endDate ? new Date(endDate) : dataManaus();
      const elapsed = currentTime.getTime() - new Date(startDate).getTime();
      return Math.min(Math.round((elapsed / estimatedMs) * 100), 100);
    } catch {
      return 0;
    }
  }

  private isLate(startTime: Date, totalTime: string): boolean {
    if (!totalTime) return false;
    try {
      const [h, m] = totalTime.split(':').map(Number);
      const estimatedMs = (h * 60 + m) * 60 * 1000;
      return (dataManaus().getTime() - startTime.getTime()) > estimatedMs;
    } catch {
      return false;
    }
  }
}
