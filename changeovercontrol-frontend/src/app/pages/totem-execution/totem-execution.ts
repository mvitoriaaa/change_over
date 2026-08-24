import {Component, computed, inject, NgZone, OnDestroy, OnInit, signal, WritableSignal} from '@angular/core';
import {TotemChecklistHeader} from './totem-checklist-header/totem-checklist-header';
import {TotemChecklistDetails} from './totem-checklist-details/totem-checklist-details';
import {TotemChecklistItems} from './totem-checklist-items/totem-checklist-items';
import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {TotemPublicService} from '../../services/checklist/totem-public.service';
import {NotificationService} from '../../services/notification-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {
  IChecklistExecution,
  IChecklistItem,
  IChecklistOccurrenceResponse,
  IChecklistResult,
  IRequirement
} from '../../models/checklist-execution';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {HttpErrorResponse} from '@angular/common/http';
import {TotemWebsocketService} from '../../services/checklist/totem-websocket.service';
import {Subscription} from 'rxjs';
import {WebsocketTopics} from '../../shared/websocket/enums/websocket-topics';
import {AuthService} from '../../services/auth.service';
import {NeedUpdateService} from '../../services/need-update-service';
import {
  websocketBodyChecklistCreateReportEvent,
  websocketBodyChecklistEscalationEvent,
  websocketBodyChecklistOperationEndedEvent,
  websocketBodyChecklistStartResultEvent,
  websocketBodyChecklistUpdateResultEvent
} from '../../shared/websocket/interfaces/websocket-messages';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {TotemChecklistAccordion} from './totem-checklist-accordion/totem-checklist-accordion';
import {AppEscalationAccordion} from '../../components/app-escalation-accordion/app-escalation-accordion';
import {AppLanguageButton} from '../../components/app-language-button/app-language-button';
import {LangService} from '../../services/lang-service';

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
  selector: 'app-totem-execution',
  imports: [
    TotemChecklistHeader,
    TotemChecklistDetails,
    TotemChecklistItems,
    TotemChecklistAccordion,
    AppEscalationAccordion,
    AppButtonComponent,
    AppLanguageButton,
    MatProgressSpinnerModule,
    RouterLink,
    TranslatePipe
  ],
  templateUrl: './totem-execution.html',
  styleUrl: './totem-execution.scss',
})
export class TotemExecution implements OnInit, OnDestroy {
  private readonly _activatedRoute: ActivatedRoute = inject(ActivatedRoute);
  private readonly _totemPublicService: TotemPublicService = inject(TotemPublicService);
  private readonly _totemWebsocket: TotemWebsocketService = inject(TotemWebsocketService);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly _router: Router = inject(Router);
  private readonly _notification: NotificationService = inject(NotificationService);
  private readonly _checklistId: WritableSignal<number> = signal(0);
  private readonly _updateView: NeedUpdateService = inject(NeedUpdateService);
  private readonly _translate: TranslateService = inject(TranslateService);
  private readonly _ngZone: NgZone = inject(NgZone);
  private readonly _langService: LangService = inject(LangService);
  private _subscriptions: Subscription = new Subscription();
  private _completionToastShown = false;

  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED,
    WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_ESCALATED,
    WebsocketTopics.CHECKLIST_OPERATION_ENDED
  ];

  protected user = computed(() => this._authService.getLoggedUser());
  protected readonly itemsOkDict: WritableSignal<Map<number, boolean>> = signal(new Map());
  protected readonly results: WritableSignal<Map<number, IChecklistResult>> = signal(new Map());
  protected readonly showResults: WritableSignal<number[]> = signal([]);
  protected readonly disabled: WritableSignal<boolean> = signal(false);
  protected readonly isLoading: WritableSignal<boolean> = signal(false);
  public checklistExecution: WritableSignal<IChecklistExecution | undefined> = signal(undefined);
  public readonly searchTerm: WritableSignal<string> = signal("");
  public readonly operators: WritableSignal<IOperatorResume[]> = signal([]);
  public readonly totalProgress: WritableSignal<ITotalProgress | undefined> = signal(undefined);

  constructor() {
    this._activatedRoute.params.subscribe({
      next: params => {
        this._checklistId.set(params['id']);
      }
    });

    this._updateView.updateView.subscribe({
      next: (val: string) => {
        if (val !== "") {
          // console.log(`Handle view update in: ${TotemExecution.name}`)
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
            dep: result.checklistItem.department?.name ?? "N/A",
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
    this._totemPublicService.getChecklistOperationById(this._checklistId())
      .then((res: IChecklistExecution) => {
        this._totemWebsocket.subscribeToTopics(...this._topics);
        this.checklistExecution = signal(res);

        this.checklistExecution()!.checklist.itensChecklist
          .sort((item1: IChecklistItem, item2: IChecklistItem) => (item1.position - item2.position));

        this.checklistExecution()!.checklist.itensChecklist.forEach((item: IChecklistItem) => {
          item.requirements.sort((req1: IRequirement, req2: IRequirement) => (req1.position - req2.position));
        });

        this.checklistExecution()!.checklist.itensChecklist.forEach((item: IChecklistItem) => {
          const result = this.checklistExecution()?.results
            .find((result: IChecklistResult) => item.id === result.checklistItem.id);
          if (result) {
            result.checklistItem = item;
            this.results().set(result.id, result);
            this.itemsOkDict().set(result.checklistItem.id, Boolean(result.endTime));
          }
        });

        this.onFilter();

        this._totemPublicService.countOccurrences(this._checklistId())
          .then(count => {
            this.totalProgress.update(prev =>
              prev ? {...prev, totalOccurrences: count} : prev
            );
          })
          .catch(() => {
          });

        if (res.results.length === 0) {
          this._router.navigate(['/totem']);
        }
      }).catch((err: HttpErrorResponse) => {
      this._router.navigate(['/totem']);
      this._notification.showError(this._translate.instant('checklistExecution.errors.loadChecklist') + (err.error?.message ?? ''));
    }).finally(() => {
      this.isLoading.set(false);
    });

  }

  private handleStartItem(): void {
    this._subscriptions.add(
      this._totemWebsocket.getTopicObservable(WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED)
        .subscribe({
          next: (res: websocketBodyChecklistStartResultEvent) => {
            const params = {
              checklistId: res.checklistOperationId,
              operatorId: res.result['operatorId']
            } satisfies IWebsocketHandler;

            if (!this.shouldProcessWebsocketEvent(params)) return;

            const updateData: Partial<IChecklistResult> = {
              startTime: res.result.startTime,
              value: "",
              operators: res.result.operators
            };

            this.updateItemsData({
              resultId: res.result.id,
              updates: updateData
            });
          }
        })
    );
  }

  private handleUpdateResult(): void {
    this._subscriptions.add(
      this._totemWebsocket.getTopicObservable(WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED)
        .subscribe({
          next: (res: websocketBodyChecklistUpdateResultEvent) => {
            const params = {
              checklistId: res.checklistOperationId,
              operatorId: res.checklistOperationResult['operatorId']
            } satisfies IWebsocketHandler;

            if (!this.shouldProcessWebsocketEvent(params)) return;

            const updateDate: Partial<IChecklistResult> = {
              value: res.checklistOperationResult.value,
              endTime: res.checklistOperationResult.endTime,
              operators: res.checklistOperationResult.operators
            }

            this.updateItemsData({
              resultId: res.checklistOperationResult.id,
              updates: updateDate
            });
            this.notifyChecklistCompleted();
          }
        })
    );
  }

  private handleCreateReport(): void {
    this._subscriptions.add(
      this._totemWebsocket.getTopicObservable(WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED)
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

  private shouldProcessWebsocketEvent(params: IWebsocketHandler): boolean {
    return this._checklistId().toString() === params.checklistId.toString();
  }

  private updateItemsData(config: { resultId: number, updates: Partial<IChecklistResult> }): void {
    const result = this.results().get(config.resultId);
    if (result) {
      const wasEscalated = result.autoEscalation;
      Object.assign(result, structuredClone(config.updates));
      if (wasEscalated) result.autoEscalation = true;
      this.itemsOkDict().set(result.checklistItem.id, Boolean(result.endTime));
      this.checklistExecution.update(exec => exec ? {...exec} : exec);
    }
    this._ngZone.run(() => this._updateView.subject.next(TotemExecution.name));
  }

  private updateReportData(reportData: any): void {
    const resultId = reportData.checklistOperationResult?.id;
    const currentItem = this.results().get(resultId);
    if (currentItem) {
      currentItem.resultReports.push(reportData);
      this.results().set(currentItem.id, currentItem);
      this._ngZone.run(() => this._updateView.subject.next(TotemExecution.name));
    }
  }

  private handleEscalation(): void {
    this._subscriptions.add(
      this._totemWebsocket.getTopicObservable(WebsocketTopics.CHECKLIST_OPERATION_RESULT_ESCALATED)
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
      this._totemWebsocket.getTopicObservable(WebsocketTopics.CHECKLIST_OPERATION_ENDED)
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

  private isChecklistCompleted(): boolean {
    const execution = this.checklistExecution();
    if (!execution || execution.checklist.itensChecklist.length === 0) return false;
    return execution.checklist.itensChecklist.every(item => {
      const result = Array.from(this.results().values()).find(r => r.checklistItem.id === item.id);
      const value = result?.value?.trim().toUpperCase();
      return Boolean(result?.startTime && result?.endTime && (value === 'SIM' || value === 'NA' || value === 'N/A'));
    });
  }

  private notifyChecklistCompleted(confirmedByOperationEnded = false): void {
    if (this._completionToastShown || (!confirmedByOperationEnded && !this.isChecklistCompleted())) return;
    this._completionToastShown = true;
    this._notification.showSuccess(this._translate.instant('checklistExecution.success.completed'));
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
      this._totemWebsocket.getTopicObservable(WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED)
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

            this._ngZone.run(() => {
              this.totalProgress.update(prev =>
                prev ? {...prev, totalOccurrences: prev.totalOccurrences + 1} : prev
              );
              this.setOperators();
              this._updateView.subject.next(TotemExecution.name);
            });
          }
        })
    );
  }


  onLoginClick(): void {
    this._router.navigate(['/login'], { state: { fromTotem: true } });
  }

  public ngOnInit(): void {
    document.body.classList.add('totem-route');
    this._langService.loadSavedLanguage();
    if (this._authService.isAuthenticated()) {
      this._authService.loadUserData().then(user => this._authService.setLoggedUser(user));
    }
    this._totemWebsocket.connect();
    this.loadChecklist();
    this.handleWebsocketMessages();
  }

  public ngOnDestroy(): void {
    document.body.classList.remove('totem-route');
    this._totemWebsocket.unsubscribeFromTopics(...this._topics);
    this._subscriptions.unsubscribe();
  }

  public onFilter(): void {
    if (!this.checklistExecution()) return;
    const searchTermLower = this.searchTerm().toLowerCase();

    const loggedUser = this.user();

    const isAdmin = loggedUser?.userRoles?.includes('ADMIN') ?? false;
    const isPublicTotem = !this._authService.isAuthenticated();

    const filteredItems = this.checklistExecution()!.results.filter((result: IChecklistResult) => {
      if (!isAdmin && !isPublicTotem) {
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
        result.checklistItem.department.name.toLowerCase().includes(searchTermLower);
    });

    this.showResults.set(filteredItems.map(result => result.id));

    if (searchTermLower === '') {
      this.updateProgress();
      this.setOperators();
    }
  }
}
