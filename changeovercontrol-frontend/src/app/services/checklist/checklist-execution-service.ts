import {computed, inject, Injectable, Signal, signal} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {
  IChecklistCreateResultReport,
  IChecklistExecution,
  IChecklistResult,
  IChecklistResultReport,
  IChecklistUpdateResult,
  IDepartmentProgress,
  IStartChecklist
} from '../../models/checklist-execution';
import {lastValueFrom, Observable} from 'rxjs';
import {environment} from '../../../environments/environment';
import {map} from 'rxjs/operators';

export interface ChecklistCardData {
  id: number;
  woNumber: string;
  lineName: string;
  woSap: string;
  partNumber: string;
  stage: string[];
  itemsFilled: number;
  totalItems: number;
  completedItems: number;
  status: string;
  estimatedTime: string;
  elapsedTime: string;
  elapsedPercentage: number;
  priority: number;
  startTime: string;
  occurrencesCount: number;
}

export interface ChecklistsApiResponse {
  checklists: ChecklistCardData[];
}

@Injectable({
  providedIn: 'root',
})
export class ChecklistExecutionService {
  private readonly _http = inject(HttpClient);

  // Signals para gerenciamento de estado
  isLoading = signal(false);
  hasError = signal(false);

  // --- MÉTODOS ORIGINAIS PRESERVADOS ---



  public getChecklistExecutionById(
    checkExeId: number
  ): Promise<IChecklistExecution> {

    return lastValueFrom(
      this._http.get<IChecklistExecution>(
        `${environment.apiUrl}/checklist-operation/${checkExeId}`
      )
    );
  }

  public startChecklistItem(resultId: number, action: IStartChecklist): Promise<IChecklistResult> {
    return lastValueFrom(
      this._http.patch<IChecklistResult>(`${environment.apiUrl}/checklist-operation/result/start/${resultId}`, action)
    );
  }

  public updateChecklistItemResult(resultId: number, action: IChecklistUpdateResult): Promise<IChecklistResult> {
    return lastValueFrom(
      this._http.patch<IChecklistResult>(`${environment.apiUrl}/checklist-operation/result/${resultId}`, action)
    );
  }

  public createChecklistResultReport(resultId: number, action: IChecklistCreateResultReport): Promise<IChecklistResultReport> {
    return lastValueFrom(
      this._http.post<IChecklistResultReport>(`${environment.apiUrl}/checklist-operation/result/${resultId}/report`, action)
    );
  }

  private _checklistMap = signal<Map<number, ChecklistCardData>>(new Map());

  readonly checklistList: Signal<ChecklistCardData[]> = computed(() =>
    Array.from(this._checklistMap().values())
  );

  setAll(checklists: ChecklistCardData[]): void {
    const map = new Map<number, ChecklistCardData>();
    checklists.forEach(c => map.set(c.id, c));
    this._checklistMap.set(map);
  }

  updateOne(updated: ChecklistCardData): void {
    this._checklistMap.update(map => {
      const next = new Map(map);
      next.set(updated.id, updated);
      return next;
    });
  }
  getById(id: number): Signal<ChecklistCardData | undefined> {
    return computed(() => this._checklistMap().get(id));
  }

  public getChecklistsInProgress(searchTerm?: string): Observable<ChecklistCardData[]> {
    return this._http.get<any[]>(`${environment.apiUrl}/checklist-operation/in-execution`)
      .pipe(
        map(operations => {
          let data = operations.map((op: any) => this.mapToCardData(op));
          if (searchTerm && searchTerm.trim()) {
            const term = searchTerm.toLowerCase().trim();
            data = data.filter(item =>
              item.woSap.toLowerCase().includes(term) ||
              item.partNumber.toLowerCase().includes(term) ||
              item.lineName.toLowerCase().includes(term)
            );
          }
          return data.sort((a, b) => a.lineName.localeCompare(b.lineName));
        })
      );
  }

  private mapToCardData(operation: any): ChecklistCardData {
    const workOrder = operation.workOrder || {};
    const checklist = operation.checklist || {};
    const results = operation.results || [];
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



    let currentStageName: string[] = isFinished
      ? ["Atividades concluídas"]
      : (operation.step || []);
    let status;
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
      stage: currentStageName,
      itemsFilled: completedItems,
      completedItems: completedItems,
      totalItems: totalItems,
      status,
      estimatedTime,
      elapsedTime,
      elapsedPercentage,
      priority: workOrder.priority || 0,
      startTime: operation.startTime,
      occurrencesCount: operation.occurrencesCount || 0
    };
  }

  // --- MÉTODOS AUXILIARES ORIGINAIS MANTIDOS ---

  private formatDuration(milliseconds: number): string {
    const hours = Math.floor(milliseconds / (1000 * 60 * 60));
    const minutes = Math.floor((milliseconds % (1000 * 60 * 60)) / (1000 * 60));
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


  public getDepartmentProgress(
    checklist: IChecklistExecution
  ): IDepartmentProgress[] {

    const departments =
      new Map<string, IDepartmentProgress>();

    const itemsMap = new Map(
      checklist.checklist.itensChecklist.map(item => [
        item.id,
        item
      ])
    );

    checklist.results.forEach(result => {

      const item =
        itemsMap.get(result.checklistItem.id);

      if (!item?.department) {
        return;
      }

      const departmentName =
        item.department.name;

      if (!departments.has(departmentName)) {

        departments.set(
          departmentName,
          {
            department: departmentName,
            completed: 0,
            total: 0,
            percentage: 0
          }
        );

      }

      const current =
        departments.get(departmentName)!;

      current.total++;

      const value =
        String(result.value ?? '')
          .trim()
          .toUpperCase();

      if (
        value === 'SIM' ||
        value === 'YES' ||
        value === 'TRUE' ||
        value === 'NA'
      ) {
        current.completed++;
      }

    });

    departments.forEach(item => {

      item.percentage =
        item.total > 0
          ? Math.round(
            (item.completed / item.total) * 100
          )
          : 0;

    });

    return [...departments.values()];

  }





  private calculateProgress(totalTime: string, startDate?: string, endDate?: string): number {
    if (!startDate) {
      return 0;
    }
    if (startDate && endDate) {
      return 100;
    }

    const activityTime: string = totalTime;
    const startTime = new Date(startDate!);

    const currentTime = endDate ? new Date(endDate) : dataManaus();
    const [hours, minutes, seconds] = activityTime.split(':').map(Number);
    const plannedDurationMs = (hours * 3600 + minutes * 60 + seconds) * 1000;
    const elapsedMs = currentTime.getTime() - startTime.getTime();

    const realProgress = endDate ? 100 : (elapsedMs / plannedDurationMs) * 100;
    return Math.min(realProgress, 100);
  }

  private isLate(startTime: Date, totalTimeString: string): boolean {
    if (!totalTimeString) return false;
    try {
      const timeParts = totalTimeString.split(':');
      const estimatedDurationMs = (parseInt(timeParts[0]) * 3600 + parseInt(timeParts[1]) * 60) * 1000;

      return (dataManaus().getTime() - startTime.getTime()) > estimatedDurationMs;
    } catch {
      return false;
    }
  }
}

export function dataManaus(): Date {
  const agora = new Date();
  const stringManaus = agora.toLocaleString('sv-SE', {timeZone: 'America/Manaus'});
  return new Date(stringManaus);

}
