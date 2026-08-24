import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  OnInit,
  Signal,
  signal,
  WritableSignal
} from '@angular/core';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {toSignal} from '@angular/core/rxjs-interop';
import {DatePipe} from '@angular/common';
import {MatAccordion} from '@angular/material/expansion';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {HttpErrorResponse} from '@angular/common/http';
import {
  AppBreadcrumbComponent,
  BreadcrumbItem
} from '../../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../../components/app-tittle/app-title.component';
import {AppButtonComponent} from '../../../../components/app-button/app-button.component';
import {OperatorChecklistDetails} from '../../execution/operator-checklist-details/operator-checklist-details';
import {OperatorChecklistViewItem} from '../operator-checklist-view-item/operator-checklist-view-item';
import {ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {ChecklistOccurrenceService} from '../../../../services/checklist/checklist-occurrence-service';
import {NotificationService} from '../../../../services/notification-service';
import {IChecklistExecution, IChecklistItem, IChecklistResult} from '../../../../models/checklist-execution';

interface IViewSummary {
  progress: number;
  itemsToGo: number;
  totalReports: number;
  totalReportsUnsolved: number;
  totalReportsSolved: number;
}

interface IViewOperatorResume {
  name: string;
  dep: string;
  time: string;
  operatorId: string;
}

@Component({
  selector: 'app-operator-checklist-view',
  imports: [
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppButtonComponent,
    OperatorChecklistDetails,
    OperatorChecklistViewItem,
    MatAccordion,
    MatProgressSpinnerModule,
    DatePipe,
    RouterLink,
    TranslatePipe
  ],
  templateUrl: './operator-checklist-view.html',
  styleUrl: './operator-checklist-view.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperatorChecklistView implements OnInit {
  private readonly _activatedRoute: ActivatedRoute = inject(ActivatedRoute);
  private readonly _router: Router = inject(Router);
  private readonly _checklistExecutionService: ChecklistExecutionService = inject(ChecklistExecutionService);
  private readonly _occurrenceService: ChecklistOccurrenceService = inject(ChecklistOccurrenceService);
  private readonly _notification: NotificationService = inject(NotificationService);
  private readonly _translate: TranslateService = inject(TranslateService);

  private readonly _checklistId: number = Number(this._activatedRoute.snapshot.params['id']);

  protected readonly breadcrumbs: WritableSignal<BreadcrumbItem[]> = signal([
    {label: '', translateKey: 'checklistView.breadcrumbs.checklist'},
    {label: '', translateKey: 'checklistView.breadcrumbs.view'}
  ]);
  protected readonly dateTimeFormat: Signal<string> = toSignal(
    this._translate.stream('checklistExecution.dateTimeFormat'),
    {initialValue: "dd/MM/yyyy 'às' HH:mm"}
  );
  public readonly checklistExecution: WritableSignal<IChecklistExecution | undefined> = signal(undefined);
  public readonly totalOccurrences: WritableSignal<number> = signal(0);

  public readonly results: Signal<IChecklistResult[]> = computed(() => {
    const execution = this.checklistExecution();
    if (!execution) return [];

    const checklistItemsById: Map<number, IChecklistItem> = new Map(
      execution.checklist.itensChecklist.map((item: IChecklistItem) => [item.id, item])
    );

    return execution.results
      .map((result: IChecklistResult) => ({
        ...result,
        checklistItem: checklistItemsById.get(result.checklistItem?.id) ?? result.checklistItem
      }))
      .sort((resultA, resultB) => resultA.checklistItem.position - resultB.checklistItem.position);
  });

  public readonly summary: Signal<IViewSummary> = computed(() => this.buildSummary(this.results()));

  public readonly itemsOkById: Signal<Map<number, boolean>> = computed(() => {
    const okById: Map<number, boolean> = new Map();
    for (const result of this.results()) {
      okById.set(result.checklistItem.id, Boolean(result.endTime));
    }
    return okById;
  });

  public readonly operators: Signal<IViewOperatorResume[]> = computed(() => this.buildOperators(this.results()));
  public readonly authorsEmptyMessageKey: Signal<string> = computed(() =>
    this.results().length > 0
      ? 'checklistExecution.noItemsInitialized'
      : 'checklistExecution.noItemsForDepartment'
  );

  public ngOnInit(): void {
    this.loadChecklist();
    this.loadOccurrenceCount();
  }

  private loadChecklist(): void {
    this._checklistExecutionService.getChecklistExecutionById(this._checklistId)
      .then((execution: IChecklistExecution) => {
        this.checklistExecution.set(execution);
      })
      .catch((err: HttpErrorResponse) => {
        this._router.navigate(['/change-over-control', 'checklist', 'operador']);
        this._notification.showError(
          this._translate.instant('checklistView.errors.loadChecklist') + (err.error?.message ?? '')
        );
      });
  }

  private loadOccurrenceCount(): void {
    this._occurrenceService.countByChecklistOperationId(this._checklistId)
      .then((count: number) => this.totalOccurrences.set(count))
      .catch(() => this.totalOccurrences.set(0));
  }

  private buildSummary(results: IChecklistResult[]): IViewSummary {
    const totalItems = results.length;
    const completedItems = results
      .filter((result: IChecklistResult) => result.value === 'SIM' || result.value === 'NA').length;

    let totalReports = 0;
    let totalReportsSolved = 0;
    let totalReportsUnsolved = 0;
    for (const result of results) {
      totalReports += result.resultReports.length;
      if (result.endTime) {
        totalReportsSolved += result.resultReports.length;
      } else {
        totalReportsUnsolved += result.resultReports.length;
      }
    }

    return {
      progress: totalItems > 0 ? Math.floor((completedItems / totalItems) * 100) : 0,
      itemsToGo: totalItems - completedItems,
      totalReports,
      totalReportsSolved,
      totalReportsUnsolved
    } satisfies IViewSummary;
  }

  private buildOperators(results: IChecklistResult[]): IViewOperatorResume[] {
    const operatorsById: Map<string, IViewOperatorResume> = new Map();
    for (const result of results) {
      for (const operator of result.operators) {
        const existing = operatorsById.get(operator.operatorId);
        if (!existing) {
          operatorsById.set(operator.operatorId, {
            name: operator.operatorName,
            dep: result.checklistItem.department?.name ?? 'N/A',
            time: operator.time,
            operatorId: operator.operatorId
          } satisfies IViewOperatorResume);
        } else {
          operatorsById.set(operator.operatorId, {...existing, time: operator.time});
        }
      }
    }
    return Array.from(operatorsById.values());
  }
}
