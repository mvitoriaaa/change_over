import {Component, computed, inject, input, OnDestroy, OnInit, Signal, signal} from '@angular/core';
import {ActionButtons} from '../../../../../components/app-table/app-table-directives';
import {AppTableComponent, TableColumn, TableData} from '../../../../../components/app-table/app-table.component';
import {MatIconButton} from '@angular/material/button';
import {MatIcon} from '@angular/material/icon';
import {MatTooltip} from '@angular/material/tooltip';
import {Router} from '@angular/router';
import {FlowResponse, FlowService,} from '../../../../../services/flow-service';
import {NotificationService} from '../../../../../services/notification-service';
import {combineLatest, Subject, takeUntil} from 'rxjs';
import {map} from 'rxjs/operators';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {FlowConfig} from '../../../flow-config';
import {MatSlideToggle} from '@angular/material/slide-toggle';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {MatDialog} from '@angular/material/dialog';
import {AppSignalAbsence} from '../../../../../components/app-signal-absence/app-signal-absence';
import {AppViewDetails, DialogData} from '../../../../../components/app-view-details/app-view-details';
import {AuthService} from '../../../../../services/auth.service';
import {HttpErrorResponse} from '@angular/common/http';

@Component({
  selector: 'app-listagem-ativados',
  imports: [
    ActionButtons,
    AppTableComponent,
    MatIcon,
    MatIconButton,
    MatTooltip,
    MatSlideToggle,
    TranslatePipe,
  ],
  templateUrl: './listagem-ativados.html',
  styleUrl: './listagem-ativados.scss',
})
export class ListagemAtivados implements OnInit, OnDestroy {
  constructor() {
    this.translate.onLangChange.pipe(takeUntil(this.destroy$)).subscribe(() => {
      this.langTick.update(v => v + 1);
    });

    toObservable(this.searchTerm)
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => {
        this.pageIndex.set(0);
        this.loadFlows();
      });

    this.textNotFound = toSignal(
      combineLatest([
        toObservable(this.searchTerm),
        toObservable(this.config),
        this.translate.stream('table.notFound.noResults'),
        this.translate.stream('table.notFound.noFlowEnabled'),
        this.translate.stream('table.notFound.noAutoScaleEnabled'),
      ]).pipe(
        map(([keyword, config, noResults, noFlowEnabled, noAutoScaleEnabled]) => {
            if ((keyword && keyword.length > 0)) {
              return noResults;
            }

            if (config?.mode === 'AUTO_SCALE') {
              return noAutoScaleEnabled;

            }

            if (config?.mode === 'approval') {
              return noFlowEnabled;
            }
          }
        )
      ),
      {initialValue: ''}
    );
  }

  private readonly router = inject(Router);
  private readonly flowService = inject(FlowService);
  private readonly toast = inject(NotificationService);
  private readonly authService = inject(AuthService);
  readonly dialog = inject(MatDialog);
  private readonly destroy$ = new Subject<void>();
  private readonly translate = inject(TranslateService);

  config = input<FlowConfig>()
  searchTerm = input<string>()

  private readonly langTick = signal(0);

  flows = signal<FlowResponse[]>([]);
  isLoading = signal(false);
  pageIndex = signal(0);
  pageSize = signal(10);
  totalElements = signal(0);
  protected textNotFound: Signal<string> = signal('');

  ngOnDestroy() {
    this.destroy$.next();
    this.destroy$.complete();
  }

  columns = toSignal(
    combineLatest([
      toObservable(this.config),
      this.translate.stream('table.columns.name'),
      this.translate.stream('table.columns.involvedDepartments'),
      this.translate.stream('table.columns.useTo'),
      this.translate.stream('table.columns.createdAt'),
      this.translate.stream('table.columns.actions'),
    ]).pipe(
      map(([config, name, departments, useTo, createdAt, actions]) => {
        const cols: TableColumn[] = [
          {key: 'title', label: name, type: 'text'},
        ];
        if (config?.mode !== 'AUTO_SCALE') {
          cols.push({key: 'useToLabel', label: useTo, type: 'text'});
        }
        cols.push(
          {key: 'departments', label: departments, type: 'text'},
          {key: 'createdAt', label: createdAt, type: 'date'},
          {key: 'actions', label: actions, type: 'action'},
        );
        return cols;
      })
    ),
    {initialValue: [] as TableColumn[]}
  );

  ngOnInit() {
    this.loadFlows();
  }

  tableData = computed<TableData[]>(() => {
    this.langTick();
    return this.flows().map(f => ({
      ...f,
      useToLabel: f.useTo ? this.translate.instant('useTo.' + f.useTo) : '—',
      sequentialLabel: f.sequential ? 'Sim' : 'Não',
      departments: f.departments && f.departments.length > 0
        ? f.departments.slice(0, 3)
          .map(d => this.translate.instant('departments.' + d.name)).join(', ') + (f.departments.length > 3 ? ' +' : '')
        : '—',
      isUserRelated: this.isUserRelatedToFlow(f),
    }));
  });

  private isUserRelatedToFlow(flow: FlowResponse): boolean {
    const loggedUser = this.authService.getLoggedUser();
    if (!loggedUser || !flow.registration) return false;

    const isTitular = flow.registration.some(
      reg => reg.user?.registrationNumber === loggedUser.registrationNumber
    );
    if (isTitular) return true;

    return flow.registration.some(reg =>
      reg.absenceSigns?.some(abs =>
        abs.temporaryRegistrations.some(
          (tr: any) => tr.user?.registrationNumber === loggedUser.registrationNumber
        )
      )
    );
  }

  private loadFlows(): void {
    this.isLoading.set(true);
    const useTo = this.config()?.mode === 'AUTO_SCALE' ? 'AUTO_SCALE' : undefined;
    const excludeUseTo = this.config()?.mode === 'AUTO_SCALE' ? undefined : 'AUTO_SCALE';
    this.flowService.getAllFlows(
      this.searchTerm() || undefined,
      this.pageIndex(),
      this.pageSize(),
      useTo,
      excludeUseTo,
      true,
    ).pipe(takeUntil(this.destroy$)).subscribe({
      next: (response) => {
        this.flows.set(response.content);
        this.totalElements.set(response.totalElements);
        this.isLoading.set(false);
      },
      error: () => {
        this.toast.showError(this.translate.instant('messages.error.loadFlowsFailed'));
        this.isLoading.set(false);
      },
    });
  }

  navigateToView(row: TableData): void {
    const useToLabels: Record<string, string> = {
      CHECKLIST: this.translate.instant('useTo.CHECKLIST'),
      FAI: this.translate.instant('useTo.FAI'),
      CHANGE_OVER_REPORT: this.translate.instant('useTo.CHANGE_OVER_REPORT'),
      AUTO_SCALE: this.translate.instant('useTo.AUTO_SCALE'),
    };
    const flowDisplay: Record<string, unknown> = {
      title: row['title'],
      departments: row['departments'],
      useTo: useToLabels[row['useTo'] as string] ?? row['useTo'],
      createdAt: row['createdAt'],
    };

    this.flowService.getFlowHistory(row['id'] as number)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (history) => {
          this.dialog.open(AppViewDetails, {
            panelClass: 'large-dialog',
            data: {
              title: this.translate.instant(
                this.config()?.mode === 'AUTO_SCALE'
                  ? 'modals.viewDetails.titleFlow'
                  : 'modals.viewDetails.titleApprove'
              ),
              items: flowDisplay,
              labels: {
                title: this.translate.instant('modals.viewDetails.labels.name'),
                departments: this.translate.instant('modals.viewDetails.labels.departments'),
                useTo: this.translate.instant('modals.viewDetails.labels.useTo'),
                createdAt: this.translate.instant('modals.viewDetails.labels.createdAt'),
              },
              history: history.content?.slice(0, 3) ?? [],
              loading: false,
              ignoredFields: [],
            } satisfies DialogData,
          });
        },
        error: () => this.toast.showError(this.translate.instant('messages.error.loadFlowHistoryFailed')),
      });
  }

  navigateToEdit(row: TableData): void {
    this.router.navigate([this.config()?.editRouteBase, row['id']]);
  }

  openSignalAbsenceMoldaBar(row: any) {
    this.flowService.getFlowById(row.id).pipe(takeUntil(this.destroy$)).subscribe({
      next: (flow) => {
        this.dialog.open(AppSignalAbsence, {
          panelClass: 'filter-modal-container',
          hasBackdrop: true,
          disableClose: true,
          data: {
            flow: flow
          },
        });
      },
      error: () => this.toast.showError(this.translate.instant('messages.error.loadFlowFailed')),
    })
  }

  onPageChange(e: any): void {
    this.pageIndex.set(e.pageIndex);
    this.pageSize.set(e.pageSize);
    this.loadFlows();
  }

  onStatusToggle(row: any) {
    const request = this.flowService.buildToggleRequest(row);
    this.flowService.updateFlow(row.id, request).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.toast.showSuccess(this.translate.instant('messages.success.flowDeactivated'));
        this.flows.update(currentFlows => currentFlows.filter(flow => flow.id !== row.id));
      },
      error: (error: HttpErrorResponse) => {
        this.flows.update(f => [...f]);

        if (this.config()?.mode === 'AUTO_SCALE') {
          if (error.status === 409) {
            if (error.error.message.includes("automática ativa para o part number")) {
              this.toast.showError(this.translate.instant('messages.error.autoScaleDuplicatePartNumber'));
              return;
            }
          }
        }

        this.toast.showError(this.translate.instant('messages.error.updateFlowFailed'));
      },
    });
  }
}
