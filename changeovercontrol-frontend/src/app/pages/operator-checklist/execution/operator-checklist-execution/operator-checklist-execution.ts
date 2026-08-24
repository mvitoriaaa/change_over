import {Component, computed, inject, OnDestroy, OnInit, signal, WritableSignal} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {OperatorChecklistHeader} from '../operator-checklist-header/operator-checklist-header';
import {OperatorChecklistDetails} from '../operator-checklist-details/operator-checklist-details';
import {OperatorChecklistItems} from '../operator-checklist-items/operator-checklist-items';
import {AppButtonComponent} from '../../../../components/app-button/app-button.component';
import {ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {NotificationService} from '../../../../services/notification-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {
  IChecklistExecution,
  IChecklistItem,
  IChecklistOccurrenceResponse,
  IChecklistResult,
  IRequirement
} from '../../../../models/checklist-execution';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {HttpErrorResponse} from '@angular/common/http';
import {WebsocketService} from '../../../../shared/websocket/services/websocket.service';
import {Subscription} from 'rxjs';
import {WebsocketTopics} from '../../../../shared/websocket/enums/websocket-topics';
import {AuthService} from '../../../../services/auth.service';
import {NeedUpdateService} from '../../../../services/need-update-service';
import {ChecklistOccurrenceService} from '../../../../services/checklist/checklist-occurrence-service';
import {
  websocketBodyChecklistCreateReportEvent,
  websocketBodyChecklistEscalationEvent,
  websocketBodyChecklistOperationEndedEvent,
  websocketBodyChecklistStartResultEvent,
  websocketBodyChecklistUpdateResultEvent
} from '../../../../shared/websocket/interfaces/websocket-messages';
import {DatePipe} from '@angular/common';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';

import {AppChecklistAccordion} from '../../../../components/app-checklist-accordion/app-checklist-accordion';
import {AppEscalationAccordion} from '../../../../components/app-escalation-accordion/app-escalation-accordion';


interface IOperatorResume {
  name: string;
  dep: string,
  time: string
  operatorId: string;
}

interface ITotalProgress {
  progress: number;
  itemsToGo: number;
  totalReports: number;
  totalReportsUnsolved: number;
  totalReportsSolved: number;
  totalOccurrences: number;
}

interface IWebsocketHandler {
  checklistId: number;
  operatorId: string;
}

@Component({
  selector: 'app-operator-checklist-execution',
  imports: [
    OperatorChecklistHeader,
    OperatorChecklistDetails,
    OperatorChecklistItems,
    AppButtonComponent,
    DatePipe,
    MatProgressSpinnerModule,
    RouterLink,
    TranslatePipe,
    AppChecklistAccordion,
    AppEscalationAccordion
  ],
  templateUrl: './operator-checklist-execution.html',
  styleUrl: './operator-checklist-execution.scss',
})
export class OperatorChecklistExecution implements OnInit, OnDestroy {
  private readonly _activatedRoute: ActivatedRoute = inject(ActivatedRoute);
  private readonly _checklistExecutionService: ChecklistExecutionService = inject(ChecklistExecutionService);
  private readonly _websocket: WebsocketService = inject(WebsocketService);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly _router: Router = inject(Router);
  private readonly _notification: NotificationService = inject(NotificationService);
  private readonly _checklistId: WritableSignal<number> = signal(0);
  private readonly _updateView: NeedUpdateService = inject(NeedUpdateService);
  private readonly _occurrenceService: ChecklistOccurrenceService = inject(ChecklistOccurrenceService);
  private readonly _translate: TranslateService = inject(TranslateService);
  private _subscriptions: Subscription = new Subscription();
  private _completionToastShown = false;

  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED,
    WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_ESCALATED,
    WebsocketTopics.CHECKLIST_OPERATION_ENDED,
  ];

  protected user = computed(() => this._authService.getLoggedUser());
  protected dateTimeFormat = toSignal(
    this._translate.stream('checklistExecution.dateTimeFormat'),
    { initialValue: "dd/MM/yyyy 'às' HH:mm" }
  );
  protected readonly itemsOkDict: WritableSignal<Map<number, boolean>> = signal(new Map());
  protected readonly results: WritableSignal<Map<number, IChecklistResult>> = signal(new Map());
  protected readonly showResults: WritableSignal<number[]> = signal([]);
  protected readonly disabled: WritableSignal<boolean> = signal(false);
  protected readonly isLoading: WritableSignal<boolean> = signal(false);
  public checklistExecution: WritableSignal<IChecklistExecution | undefined> = signal(undefined);
  public readonly searchTerm: WritableSignal<string> = signal("");
  public readonly operators: WritableSignal<IOperatorResume[]> = signal([]);
  public readonly totalProgress: WritableSignal<ITotalProgress | undefined> = signal(undefined);
  public hasRole = false;

  public authorsEmptyMessageKey(): string {
    const hasItemsForDepartment = this._authService.hasRole('ADMIN')
      ? this.results().size > 0
      : Array.from(this.results().values()).some(result =>
        this.user().departments?.some(department =>
          department.id === result.checklistItem.department?.id
        )
      );

    return hasItemsForDepartment
      ? 'checklistExecution.noItemsInitialized'
      : 'checklistExecution.noItemsForDepartment';
  }

  constructor() {
    this._activatedRoute.params.subscribe({
      next: params => {
        this._checklistId.set(params['id']);
      }
    });

    this._updateView.updateView.subscribe({
      next: (val: string) => {
        if (val !== "") {
          this.setOperators();
          this.updateProgress();
        }
      }
    });
  }

  private setOperators(): void {
    if (this.results().size === 0) return;

    const opAuxList: Map<string, IOperatorResume> = new Map();
    for (const result of this.results().values()) {
      for (const operator of result.operators) {
        if (!opAuxList.has(operator.operatorId)) {
          opAuxList.set(operator.operatorId, {
            name: operator.operatorName,
             dep: result.checklistItem.department?.name ?? result.checklistItem.department?.description ?? "N/A",
            time: operator.time,
            operatorId: operator.operatorId
          } satisfies IOperatorResume);
        } else {
          opAuxList.get(operator.operatorId)!.time = operator.time;
        }
      }
    }

    this.operators.set(Array.from(opAuxList.values()));
  };

  private isChecklistCompleted(): boolean {
    const execution = this.checklistExecution();
    if (!execution || execution.checklist.itensChecklist.length === 0) {
      return false;
    }

    return execution.checklist.itensChecklist.every(item => {
      const result = Array.from(this.results().values()).find(
        candidate => candidate.checklistItem.id === item.id
      );
      const normalizedValue = result?.value?.trim().toUpperCase();

      return Boolean(
        result?.startTime &&
        result?.endTime &&
        (normalizedValue === 'SIM' || normalizedValue === 'NA' || normalizedValue === 'N/A')
      );
    });
  }

  private notifyChecklistCompleted(confirmedByOperationEnded = false): void {
    if (
      this._completionToastShown ||
      (!confirmedByOperationEnded && !this.isChecklistCompleted())
    ) {
      return;
    }

    this._completionToastShown = true;
    this._notification.showSuccess(
      this._translate.instant('checklistExecution.success.completed')
    );
  }
  private updateProgress(): void {
    const checklistOp = this.checklistExecution()!;
    const totalItems = checklistOp.checklist.itensChecklist.length;
    const results = Array.from(this.results().values());
    const completedItems = results.filter(result =>
      result.value === "SIM" || result.value === "NA"
    ).length;

    const progress = totalItems > 0 ? (completedItems / totalItems) * 100 : 0;
    const itemsToGo = totalItems - completedItems;
    let reportSolved = 0;
    let reportUnsolved = 0;
    const totalReports = results
      .map((result: IChecklistResult) => {
        if (result.resultReports.length > 0) {
          if (result.endTime) {
            reportSolved += result.resultReports.length;
          } else {
            reportUnsolved += result.resultReports.length;
          }
        }
        return result
      }).reduce((total, result) => total + result.resultReports.length, 0);

    this.totalProgress.set({
        progress: Math.floor(progress),
        itemsToGo: itemsToGo,
        totalReports: totalReports,
        totalReportsUnsolved: reportUnsolved,
        totalReportsSolved: reportSolved,
        totalOccurrences: this.totalProgress()?.totalOccurrences ?? 0
      } satisfies ITotalProgress
    );
  }

  private loadChecklist(): void {
    this.isLoading.set(true);

    this._checklistExecutionService.getChecklistExecutionById(this._checklistId())
      .then((res: IChecklistExecution) => {
        this._websocket.subscribeToTopics(...this._topics);
        this.checklistExecution = signal(res);

        this.checklistExecution()!.checklist.itensChecklist
          .sort((item1: IChecklistItem, item2: IChecklistItem) =>
            item1.position - item2.position
          );

        this.checklistExecution()!.checklist.itensChecklist.forEach(
          (item: IChecklistItem) => {
            item.requirements.sort(
              (req1: IRequirement, req2: IRequirement) =>
                req1.position - req2.position
            );
          }
        );

        this.checklistExecution()!.checklist.itensChecklist.forEach(
          (item: IChecklistItem) => {
            const result = this.checklistExecution()?.results.find(
              (result: IChecklistResult) =>
                item.id === result.checklistItem.id
            );

            if (result) {
              result.checklistItem = item;
              this.results().set(result.id, result);
              this.itemsOkDict().set(
                result.checklistItem.id,
                Boolean(result.endTime)
              );
            }
          }
        );

        this._completionToastShown = this.isChecklistCompleted();
        this.onFilter();

        this._occurrenceService.countByChecklistOperationId(this._checklistId())
          .then(count => {

            this.totalProgress.update(prev =>
              prev
                ? {
                  ...prev,
                  totalOccurrences: count
                }
                : prev
            );
          })
          .catch(error => {
            console.error('Erro ao contar ocorrências:', error);
          });

        if (res.results.length === 0) {
          this._router.navigate([
            '/change-over-control',
            'checklist',
            'operador'
          ]);
        }
      })
      .catch((err: HttpErrorResponse) => {
        console.error('Erro ao carregar checklist:', err);

        this._router.navigate([
          '/change-over-control',
          'checklist',
          'operador'
        ]);

        this._notification.showError(
          this._translate.instant(
            'checklistExecution.errors.loadChecklist'
          ) + (err.error?.message ?? '')
        );
      })
      .finally(() => {
        this.isLoading.set(false);
      });
  }

  private handleStartItem(): void {

    this._subscriptions.add(
      this._websocket
        .getTopicObservable(
          WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED
        )
        .subscribe({

          next: (
            res: websocketBodyChecklistStartResultEvent
          ) => {

            const params = {
              checklistId: res.checklistOperationId,
              operatorId: res.result['operatorId']
            } satisfies IWebsocketHandler;

            if (!this.shouldProcessWebsocketEvent(params)) {
              return;
            }

            const result =
              this.results().get(res.result.id);

            if (!result) {
              return;
            }

            const wasEscalated =
              result.autoEscalation;

            result.startTime =
              res.result.startTime;

            result.operators =
              structuredClone(
                res.result.operators
              );

            if (wasEscalated) {
              result.autoEscalation = true;
            }

            this.itemsOkDict().set(
              result.checklistItem.id,
              Boolean(result.endTime)
            );

            this._updateView.subject.next(
              OperatorChecklistExecution.name
            );

          }

        })
    );

  }
  private handleUpdateResult(): void {

    this._subscriptions.add(
      this._websocket
        .getTopicObservable(
          WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED
        )
        .subscribe({

          next: (
            res: websocketBodyChecklistUpdateResultEvent
          ) => {
            const params = {
              checklistId: res.checklistOperationId,
              operatorId:
                res.checklistOperationResult['operatorId']
            } satisfies IWebsocketHandler;

            if (!this.shouldProcessWebsocketEvent(params)) {
              return;
            }

            const updateDate: Partial<IChecklistResult> = {
              value: res.checklistOperationResult.value,
              endTime: res.checklistOperationResult.endTime,
              operators: res.checklistOperationResult.operators
            };

            this.updateItemsData({
              resultId: res.checklistOperationResult.id,
              updates: updateDate
            });

          }

        })
    );
  }
  private handleCreateReport(): void {
    this._subscriptions.add(
      this._websocket.getTopicObservable(WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED)
        .subscribe({
          next: (report: websocketBodyChecklistCreateReportEvent) => {
            const params = {
              checklistId: report.checklistOperationId,
              operatorId: report.checklistOperationResultReport['operatorId']
            } satisfies IWebsocketHandler;

            if (!this.shouldProcessWebsocketEvent(params)) return;
            this.updateReportData(report.checklistOperationResultReport);
          }
        })
    );
  }

  private shouldProcessWebsocketEvent(
    params: IWebsocketHandler
  ): boolean {

    return this._checklistId().toString()
      === params.checklistId.toString();

  }

  private updateItemsData(config: {
    resultId: number,
    updates: Partial<IChecklistResult>
  }): void {

    const result = this.results().get(config.resultId);

    if (result) {
      const wasEscalated = result.autoEscalation;

      Object.assign(
        result,
        structuredClone(config.updates)
      );

      if (wasEscalated) {
        result.autoEscalation = true;
      }

      this.itemsOkDict().set(
        result.checklistItem.id,
        Boolean(result.endTime)
      );

      const shouldRefreshChecklist =
        result.value === 'SIM' ||
        result.value === 'NAO' ||
        result.value === 'NA';

      if (shouldRefreshChecklist) {

        this._checklistExecutionService
          .getChecklistExecutionById(this._checklistId())
          .then(updatedExecution => {

            this.checklistExecution.set(updatedExecution);

            this._updateView.subject.next(
              OperatorChecklistExecution.name
            );

            this.notifyChecklistCompleted();

          });

      }
    }

  }


  private updateReportData(reportData: any): void {
    const resultId = reportData.checklistOperationResult?.id;
    const currentItem = this.results().get(resultId);
    if (currentItem) {
      currentItem.resultReports.push(reportData);
      this.results().set(currentItem.id, currentItem);
      this._updateView.subject.next(OperatorChecklistExecution.name);
    }
  }

  private handleEscalation(): void {
    this._subscriptions.add(
      this._websocket.getTopicObservable(WebsocketTopics.CHECKLIST_OPERATION_RESULT_ESCALATED)
        .subscribe({
          next: (event: websocketBodyChecklistEscalationEvent) => {
            if (this._checklistId().toString() !== event.checklistOperationId.toString()) return;
            event.escalatedResultIds.forEach(resultId => {
              this.updateItemsData({ resultId, updates: { autoEscalation: true } });
            });
          }
        })
    );
  }

  private handleOperationEnded(): void {
    this._subscriptions.add(
      this._websocket.getTopicObservable(WebsocketTopics.CHECKLIST_OPERATION_ENDED)
        .subscribe({
          next: (res: websocketBodyChecklistOperationEndedEvent) => {
            if (this._checklistId().toString() !== res.id.toString()) return;
            this.checklistExecution.update(exec =>
              exec ? {...exec, endTime: res.endTime, status: 'FINISHED'} : exec
            );

            if (res.totalItems > 0 && res.completedItems >= res.totalItems) {
              this.notifyChecklistCompleted(true);
            }
          }
        })
    );
  }

  private handleWebsocketMessages(): void {
    this.handleStartItem()
    this.handleUpdateResult()
    this.handleCreateReport()
    this.handleCreateOccurrence()
    this.handleEscalation()
    this.handleOperationEnded()
  }

  private handleCreateOccurrence(): void {
    this._subscriptions.add(
      this._websocket.getTopicObservable(WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED)
        .subscribe({
          next: (occurrence: IChecklistOccurrenceResponse) => {
            const result = this.results().get(occurrence.checklistOperationResultId);
            if (!result) return;

            const alreadyExists = result.operators.some(
              op => op.action === 'REPORT' && op.operatorId === occurrence.createdBy
            );
            if (!alreadyExists) {
              result.operators.push({
                id: 0,
                action: 'REPORT',
                time: occurrence.createdAt,
                value: null,
                operatorId: occurrence.createdBy,
                operatorName: occurrence.operatorName ?? occurrence.createdBy
              });
            }

            this.totalProgress.update(prev =>
              prev ? {...prev, totalOccurrences: prev.totalOccurrences + 1} : prev
            );
            this.setOperators();
            this._updateView.subject.next(OperatorChecklistExecution.name);
          }
        })
    );
  }


  public ngOnInit(): void {
    if (this._authService.isAuthenticated()) {
      this._authService.loadUserData().then((user) => {
        this._authService.setLoggedUser(user);
        this.loadChecklist();
      })
      this.handleWebsocketMessages();
    }


    this.hasRole = this._authService.hasRole(
      'ADMIN',
      'COORDINATOR_CHECKLIST_OPERATOR',
      'MANAGER_CHECKLIST_OPERATOR'
    );
  }

  public ngOnDestroy(): void {
    this._websocket.unsubscribeFromTopics(...this._topics);
    this._subscriptions.unsubscribe();
  }

  public onFilter(): void {
    if (!this.checklistExecution()) return;
    const searchTermLower = this.searchTerm().toLowerCase();

    const loggedUser = this.user();

    const isAdmin = loggedUser?.userRoles?.includes('ADMIN') ?? false;

    const filteredItems = this.checklistExecution()!.results.filter((result: IChecklistResult) => {
      if (!isAdmin) {
        const belongsToUserDept = result.checklistItem.department &&
          loggedUser?.departments?.some((dep: any) => dep.id === result.checklistItem.department.id);

        if (!belongsToUserDept) {
          return false;
        }
      }

      if (searchTermLower === '') {
        return true;
      }

      return result.checklistItem.description.toLowerCase().includes(searchTermLower) ||
        result.checklistItem.post.name.toLowerCase().includes(searchTermLower) ||
        (result.checklistItem.department?.description ?? result.checklistItem.department?.name ?? '').toLowerCase().includes(searchTermLower);
    });

    this.showResults.set(
      filteredItems.sort((item1: IChecklistResult, item2: IChecklistResult) => (item1.checklistItem.position - item2.checklistItem.position))
        .map(result => result.id));

    if (searchTermLower === '') {
      this.updateProgress();
      this.setOperators();
    }
  }
}
