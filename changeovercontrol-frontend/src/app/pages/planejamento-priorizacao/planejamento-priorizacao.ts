import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  OnDestroy,
  OnInit,
  Signal,
  signal,
  ViewChild
} from '@angular/core';
import {CommonModule, DatePipe} from '@angular/common';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {combineLatest, Subscription} from 'rxjs';
import {debounceTime, distinctUntilChanged, map} from 'rxjs/operators';
import {PageEvent} from '@angular/material/paginator';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {AppPageHeaderComponent} from '../../shared/components/app-page-header/app-page-header.component';

import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {
  AppFilterModalComponent,
  FilterPayload,
  SmtLine
} from '../../components/app-filter-modal/app-filter-modal.component';
import {AppTableComponent, TableColumn, TableData} from '../../components/app-table/app-table.component';
import {BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {MatDividerModule} from '@angular/material/divider';
import {
  SortCriteria,
  WorkOrderFilters,
  WorkOrderHistoryItem,
  WorkOrderService
} from '../../services/work-order-service';
import {WebsocketService} from '../../shared/websocket/services/websocket.service';
import {AuthService} from '../../services/auth.service';
import {AppModalPriorityComponent} from '../../components/app-modal-priority/app-modal-priority.component';
import {
  AppModalReorderConfirmComponent
} from '../../components/app-modal-reorder-confirm/app-modal-reorder-confirm.component';
import {
  AppModalReplaceConfirmComponent
} from '../../components/app-modal-replace-confirm/app-modal-replace-confirm.component';
import {MatDialog} from '@angular/material/dialog';
import {AppViewDetails} from '../../components/app-view-details/app-view-details';
import {Status} from '../../shared/enums/status';
import {WebsocketTopics} from '../../shared/websocket/enums/websocket-topics';
import {NotificationService} from '../../services/notification-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {LangService} from '../../services/lang-service';
import {AppCadastroWorkOrder} from '../../components/app-cadastro-work-order/app-cadastro-work-order';


export enum TaskStatus {
  NO_STARTED = 'NO_STARTED',
  IN_PROGRESS = 'IN_PROGRESS',
  COMPLETED = 'COMPLETED',
  CANCELLED = 'CANCELLED',
}

@Component({
  selector: 'app-planejamento-priorizacao',
  standalone: true,
  imports: [
    CommonModule, AppPageHeaderComponent, AppButtonComponent,
    AppTableComponent, MatDividerModule,
    MatProgressSpinnerModule, AppModalPriorityComponent, AppModalReorderConfirmComponent,
    AppModalReplaceConfirmComponent, TranslatePipe
  ],
  templateUrl: './planejamento-priorizacao.html',
  styleUrl: './planejamento-priorizacao.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [DatePipe]
})

export class PlanejamentoPriorizacaoComponent implements OnInit, OnDestroy {

  readonly dialog = inject(MatDialog);
  private langService = inject(LangService);

  @ViewChild(AppFilterModalComponent) filterModal!: AppFilterModalComponent;
  public workOrderService = inject(WorkOrderService);
  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.WO_PRIORITY_UPDATED,
    WebsocketTopics.WO_CREATED,
    WebsocketTopics.WO_STATUS_UPDATED,
  ];
  private translate = inject(TranslateService);
  private websocketService = inject(WebsocketService);
  private authService = inject(AuthService);
  private toastService = inject(NotificationService);

  private subscriptions = new Subscription();
  private pendingPriorityUpdate: { row: TableData; newPriority: number } | null = null;

  protected notFoundtxt: Signal<string> = signal('');


  private refreshTrigger = signal(0);
  isPriorityModalVisible = signal(false);
  isReorderConfirmModalVisible = signal(false);
  isReplaceConfirmModalVisible = signal(false);
  conflictingPriority = signal(0);
  activeTab = signal<'atuais' | 'historico'>('atuais');

  private readonly sortPropertyMap: { [key: string]: string } = {
    quantidade: 'quantity',
    priority: 'priority',
    dataAbertura: 'openedAt',
    dataFinalizacao: 'finalizedAt',
  };

  sortState = signal<SortCriteria[]>([
    {property: this.sortPropertyMap['dataAbertura'], direction: 'desc'},
  ]);

  breadcrumbs = computed<BreadcrumbItem[]>(() => [
    {label: this.translate.instant('breadcrumb.planning')},
    {label: this.translate.instant('titles.workOrders')}
  ]);


  activeSortForTable = computed(() => {
    const state = this.sortState();
    const activeSort: { [key: string]: string | null } = {};

    state.forEach(sort => {
      const frontEndKey = Object.keys(this.sortPropertyMap).find(
        key => this.sortPropertyMap[key] === sort.property
      );
      if (frontEndKey) {
        activeSort[frontEndKey] = sort.direction;
      }

    });
    return activeSort;
  });

  currentTableColumns = computed(() =>
    this.activeTab() === 'atuais'
      ? this.tableColumnsAtuais()
      : this.tableColumnsHistorico()
  );

  selectTab(tab: 'atuais' | 'historico'): void {
    this.activeTab.set(tab);
    this.pageIndex.set(0);
  }

  historyLoading = signal(false);
  pageSize = signal(10);
  pageIndex = signal(0);
  activeFilters = signal<WorkOrderFilters>({});

  hasActiveFilters = computed(() => {
    const filters = this.activeFilters();

    return Object.values(filters).some(value => {
      if (Array.isArray(value)) return value.length > 0;
      if (typeof value === 'object' && value !== null) return Object.values(value).some(v => v !== null);
      return value !== null;
    });
  });

  private searchInput = signal('');
  searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(300), distinctUntilChanged()),
    {initialValue: ''}
  );

  private allWorkOrders = signal<TableData[]>([]);

  totalItemsFromServer = signal(0);

  tableData = computed(() => {
    if (this.isLoading()) {
      return [];
    }
    return this.allWorkOrders();
  });


  private params = computed(() => ({
    page: this.pageIndex(),
    size: this.pageSize(),
    filters: this.activeFilters(),
    sort: this.sortState(),
    keyword: this.searchTerm()
  }));

  constructor() {
    effect(() => {
      this.updateTranslatableContent();
      this.langService.currentLanguage();
    });

    effect(() => {
      this.activeTab();
      this.params();
      this.refreshTrigger();
      this.refreshTableData();
    });
    this.notFoundtxt = toSignal(
      combineLatest([
        toObservable(this.activeTab),
        toObservable(this.searchTerm),
        toObservable(this.hasActiveFilters),
        this.translate.stream('table.notFound.noResults'),
        this.translate.stream('table.notFound.noCurrentWorkOrders'),
        this.translate.stream('table.notFound.noHistoryWorkOrders')
      ]).pipe(
        map(([currentTab, keyword, hasFilters, noResults, noCurrentWO, noHistoryWO]) => {
          // ✅ Se há busca ou filtros ativos, mostra "não encontrado"
          if ((keyword && keyword.length > 0) || hasFilters) {
            return noResults;
          }
          if (currentTab === 'atuais') {
            return noCurrentWO;
          } else {
            return noHistoryWO;
          }
        })
      ),
      {initialValue: ''}
    );
  }

  isLoading = computed(() => {
    return this.workOrderService.loading();
  });

  private updateTranslatableContent(): void {
    const currentTab = this.activeTab();
  }

  ngOnInit(): void {
    this.langService.currentLanguage();
    this.loadPartNumbers();
    this.loadSmtLines();
    this.subscriptions.add(
      this.translate.onDefaultLangChange.subscribe(() => {
        this.updateTranslatableContent();
      })
    );
    if (this.authService.isAuthenticated()) {
      this.websocketService.subscribeToTopics(...this._topics);

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.WO_CREATED)
          .subscribe(newWorkOrder => {
              this.toastService.showSuccess(this.translate.instant('messages.success.newWorkOrderCreated'));
              this.loadPartNumbers();
              this.loadSmtLines();
              this.refreshTrigger.update(count => count + 1);
            }
          )
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.WO_PRIORITY_UPDATED)
          .subscribe(updatePayload => {
              this.refreshTrigger.update(count => count + 1);
            }
          )
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.WO_STATUS_UPDATED)
          .subscribe(updatePayload => {
            this.toastService.showSuccess(this.translate.instant('messages.success.statusUpdated'));
            this.refreshTrigger.update(count => count + 1);
          })
      );
    }
  }

  ngOnDestroy(): void {
    this.websocketService.unsubscribeFromTopics(...this._topics);
    this.subscriptions.unsubscribe();
  }

  onPriorityUpdated(event: { row: TableData; newPriority: number }): void {
    const {row, newPriority} = event;

    const isPriorityTaken = this.allWorkOrders().some(
      (item) =>
        item['priority'] === newPriority &&
        item['workOrder'] !== row['workOrder'] &&
        item['status'] !== 'CANCELLED'
    );

    if (isPriorityTaken) {
      this.pendingPriorityUpdate = {row, newPriority};
      this.conflictingPriority.set(newPriority);
      this.isPriorityModalVisible.set(true);
    } else {
      const idWo = row['id'];
      this.workOrderService
        .setWorkOrderPriority(idWo, newPriority, false)
        .subscribe({
          next: () => {
            this.toastService.showSuccess(this.translate.instant('messages.success.priorityUpdatedManually'));
          },
          error: (err) => {
            console.error('Erro ao atualizar prioridade:', err);
            this.toastService.showError(this.translate.instant('messages.error.priorityUpdateFailed'));
          },
        });
    }
  }

  handleReorderConfirmModalClose(confirmed: boolean): void {
    this.isReorderConfirmModalVisible.set(false);
    const pendingUpdate = this.pendingPriorityUpdate;
    if (confirmed && pendingUpdate) {
      const {row, newPriority} = pendingUpdate;
      const idRow = row['id'];
      this.workOrderService
        .setWorkOrderPriority(idRow, newPriority, true)
        .subscribe({
          next: () => {
            this.toastService.showSuccess(this.translate.instant('messages.success.automaticReorderCompleted'));
          },
          error: (err) => {
            console.error('Erro ao reordenar prioridade:', err);
            this.toastService.showError(this.translate.instant('messages.error.priorityReorderFailed'));
            this.revertUi();
          },
        });
    } else {
      this.revertUi();
    }
    this.pendingPriorityUpdate = null;
  }

  handleReplaceConfirmModalClose(confirmed: boolean): void {
    this.isReplaceConfirmModalVisible.set(false);
    const pendingUpdate = this.pendingPriorityUpdate;
    if (confirmed && pendingUpdate) {
      const {row, newPriority} = pendingUpdate;
      const idRow = row['id'];
      this.workOrderService
        .setWorkOrderPriority(idRow, newPriority, false)
        .subscribe({
          next: () => {
            this.toastService.showSuccess(this.translate.instant('messages.success.itemReplaceCompleted'));

          },
          error: (err) => {
            console.error('Erro ao substituir prioridade:', err);
            this.toastService.showError(this.translate.instant('messages.error.replaceFailed'));
            this.revertUi();
          },
        });
    } else {
      this.revertUi();
    }
    this.pendingPriorityUpdate = null;
  }

  onSortChanged(sortEvent: { key: string; direction: string }): void {
    const property = this.sortPropertyMap[sortEvent.key];
    if (!property) return;

    this.sortState.update(currentSorts => {
      let newSorts = [...currentSorts];

      if (sortEvent.key === 'priority' && sortEvent.direction !== 'clear') {
        newSorts = newSorts.filter(
          (sort) => sort.property !== this.sortPropertyMap['dataAbertura']
        );
      }

      if (sortEvent.direction === 'clear') {
        newSorts = newSorts.filter(s => s.property !== property);
        if (newSorts.length === 0) {
          return [{property: this.sortPropertyMap['dataAbertura'], direction: 'desc'}];
        }
        return newSorts;
      }
      if (property === 'priority') {
        const dateSort = currentSorts.find(s => s.property === 'openedAt') ||
          {property: this.sortPropertyMap['dataAbertura'], direction: 'desc'};
        return [
          {property, direction: sortEvent.direction},
          dateSort,

        ];
      }

      const existingIndex = newSorts.findIndex(s => s.property === property);
      if (existingIndex > -1) {
        newSorts[existingIndex].direction = sortEvent.direction;
      } else {
        newSorts.push({property, direction: sortEvent.direction});
      }

      return newSorts;
    });
  }

  handlePriorityModalClose(result: string | null): void {
    this.isPriorityModalVisible.set(false);
    if (result === 'reorder') {
      this.isReorderConfirmModalVisible.set(true);
    } else if (result === 'replace') {
      this.isReplaceConfirmModalVisible.set(true);
    } else {
      this.revertUi();
      this.pendingPriorityUpdate = null;
    }
  }

  private refreshTableData(): void {
    const currentParams = this.params();
    const currentTab = this.activeTab();
    this.workOrderService.loading.set(true);
    this.allWorkOrders.set([]);
    this.workOrderService
      .getWorkOrders(currentParams.page, currentParams.size,
        currentParams.filters, currentTab,
        currentParams.sort, currentParams.keyword)
      .subscribe({
        next: (result) => {
          this.totalItemsFromServer.set(result.totalItems);
          this.allWorkOrders.set(result.tableData);
        },
        error: (error) => {
          this.allWorkOrders.set([]);
        },
        complete: () => {
          this.workOrderService.loading.set(false);
        }
      })
  }

  private revertUi(): void {
    const pendingUpdate = this.pendingPriorityUpdate;
    if (!pendingUpdate) return;
    this.allWorkOrders.update((currentData) =>
      currentData.map((item) =>
        item['workOrder'] === pendingUpdate.row['workOrder'] ? {...item} : item
      )
    );
  }

  onSearchChange(searchValue: string): void {
    this.searchInput.set(searchValue);
    this.pageIndex.set(0);
  }

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
  }

  currentAppliedFilters = signal<FilterPayload | null>(null);

  workOrderData = signal<TableData | null>(null);

  private rawWorkOrderHistory = signal<WorkOrderHistoryItem[]>([]);

  onTableAction(event: { action: string; row: TableData }): void {

    const propertyOrder = [
      'woSap',
      'partNumber',
      'quantidade',
      'dataAbertura',
      'linhaSmt',
      'priority',
      'status',
      'grupo'
    ];
    const orderedRow: TableData = {};

    propertyOrder.forEach(key => {
      if (event.row.hasOwnProperty(key)) {
        orderedRow[key] = event.row[key];
      }
    });
    Object.keys(event.row).forEach(key => {
      if (!orderedRow.hasOwnProperty(key)) {
        orderedRow[key] = event.row[key];
      }
    });

    this.workOrderData.set(orderedRow);
    this.rawWorkOrderHistory.set([]);
    this.historyLoading.set(true);

    this.workOrderService.getWorkOrderHistory(event.row['id']).subscribe({
      next: (history) => {
        this.rawWorkOrderHistory.set(history);
        this.historyLoading.set(false);
        this.openViewDetails();
      },
      error: (err) => {
        console.error('Erro ao buscar histórico da WO:', err);
        this.historyLoading.set(false);
      },
    });
  }

  partNumberOptions = signal<string[]>([]);
  smtLines = signal<SmtLine[]>([]);

  private loadPartNumbers(): void {
    this.workOrderService.getPartNumbers().subscribe({
      next: (data: any[]) => {
        const partNumbers = data.map(item => {
          return item.partNumber || item.code || item.name || item.number || item.toString();
        });
        this.partNumberOptions.set(partNumbers);
      },
      error: (error) => {
        this.partNumberOptions.set([]);
        console.error('Erro ao carregar part numbers:', error);
      }
    });
  }

  public loadSmtLines(): void {
    this.workOrderService.getSmtLines().subscribe({
      next: (data: any[]) => {
        const smtTasks = data.map((item, index) => {
          const smtLineName = item.smtLine || item.line || item.name || item.code || `SMT-${index + 1}`;
          return {
            id: (index + 1).toString(),
            name: smtLineName,
            completed: false
          };
        });
        this.smtLines.set(smtTasks);
      },
      error: (error) => {
        this.smtLines.set([]);
        console.error('Erro ao carregar linhas SMT:', error);
      }
    });
  }

  openCadastroWorkOrderDialog(): void {
    this.dialog.open(AppCadastroWorkOrder, {
      panelClass: 'filter-modal-container',
      hasBackdrop: true,
      disableClose: true,
      data: {
        onSuccess: () => {
          this.refreshTrigger.update(count => count + 1);
        },
      },
    });
  }

  openFilterModal(): void {
    const dialogRef = this.dialog.open(AppFilterModalComponent, {
      panelClass: 'filter-modal-container',
      hasBackdrop: true,
      disableClose: true,
      data: {
        viewType: false,
        statusList: Object.values(TaskStatus),
        partNumbers: this.partNumberOptions(),
        smtLines: this.smtLines(),
        currentFilters: this.currentAppliedFilters()
      }
    });

    dialogRef.afterOpened().subscribe(() => {
      const componentInstance = dialogRef.componentInstance;

      dialogRef.backdropClick().subscribe(() => {
        if (componentInstance && !componentInstance.isClosing) {
          componentInstance.afterCloseFilter();
        }
      });
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result?.wofilters) {
        this.currentAppliedFilters.set(result.wofilters);
        this.activeFilters.set({
          priorities: result.wofilters.priorities || [],
          partNumbers: result.wofilters.partNumbers || [],
          smtLines: result.wofilters.smtLines || [],
          statuses: result.wofilters.statuses || [],
          startDate: result.wofilters.startDate,
          endDate: result.wofilters.endDate,
        });
        this.pageIndex.set(0);
      } else if (result === null) {
        this.currentAppliedFilters.set(null);
        this.activeFilters.set({});
        this.pageIndex.set(0);
      }
    });
  }

  openViewDetails(): void {
    const labels = this.mapWorkOrderLabels();
    const valueTranslations = this.mapWorkOrderValueTranslations();

    const dialogRef = this.dialog.open(AppViewDetails, {
      panelClass: 'large-dialog',
      data: {
        title: this.translate.instant('modals.viewDetails.titleWO'),
        labels: labels,
        valueTranslations: valueTranslations,
        items: this.workOrderData(),
        history: this.rawWorkOrderHistory(),
        loading: this.historyLoading(),
      },

    });
    dialogRef.afterClosed().subscribe(result => {
    });
  }

  tableColumnsAtuais = toSignal(
    combineLatest([
      this.translate.stream('table.columns.woSap'),
      this.translate.stream('table.columns.partNumber'),
      this.translate.stream('table.columns.smtLine'),
      this.translate.stream('table.columns.priority'),
      this.translate.stream('table.columns.openingDate'),
      this.translate.stream('table.columns.statusChangeOver'),
      this.translate.stream('table.columns.actions')
    ]).pipe(
      map(([woSap, partNumber, smtLine, priority, openingDate, statusChangeOver, actions]) => [
        {key: 'woSap', label: woSap, type: 'text'},
        {key: 'partNumber', label: partNumber, type: 'text'},
        {key: 'linhaSmt', label: smtLine, type: 'text'},
        {key: 'priority', label: priority, type: 'priority', sortable: true},
        {key: 'dataAbertura', label: openingDate, type: 'date', sortable: true},
        {key: 'status', label: statusChangeOver, type: Status},
        {key: 'actions', label: actions, type: 'action'},
      ] as TableColumn[])
    ),
    {initialValue: [] as TableColumn[]}
  );


  tableColumnsHistorico = toSignal(
    combineLatest([
      this.translate.stream('table.columns.woSap'),
      this.translate.stream('table.columns.partNumber'),
      this.translate.stream('table.columns.smtLine'),
      this.translate.stream('table.columns.openingDate'),
      this.translate.stream('table.columns.statusChangeOver'),
      this.translate.stream('table.columns.actions')
    ]).pipe(
      map(([woSap, partNumber, smtLine, openingDate, statusChangeOver, actions]) => [
        {key: 'woSap', label: woSap, type: 'text'},
        {key: 'partNumber', label: partNumber, type: 'text'},
        {key: 'linhaSmt', label: smtLine, type: 'text'},
        {key: 'dataAbertura', label: openingDate, type: 'date', sortable: true},
        {key: 'status', label: statusChangeOver, type: Status},
        {key: 'actions', label: actions, type: 'action'},
      ] as TableColumn[])
    ),
    {initialValue: [] as TableColumn[]}
  );

  private mapWorkOrderLabels(): { [key: string]: string } {
    return {
      'workOrder': this.translate.instant('table.columns.workOrder'),
      'woSap': this.translate.instant('table.columns.woSap'),
      'woSapNumber': this.translate.instant('table.columns.woSap'),
      'partNumber': this.translate.instant('table.columns.partNumber'),
      'partNumberDescription': this.translate.instant('workOrder.modalHistory.partNumberDescription'),
      'smtLine': this.translate.instant('table.columns.smtLine'),
      'linhaSmt': this.translate.instant('table.columns.smtLine'),
      'priority': this.translate.instant('table.columns.priority'),
      'woPriority': this.translate.instant('table.columns.priority'),
      'openingDate': this.translate.instant('table.columns.openingDate'),
      'dataAbertura': this.translate.instant('table.columns.openingDate'),
      'status': this.translate.instant('table.columns.statusChangeOver'),
      'statusChangeOver': this.translate.instant('table.columns.statusChangeOver'),
      'quantidade': this.translate.instant('table.columns.quantity'),
      'ppidInicial': this.translate.instant('table.columns.initialPpid'),
      'ppidFinal': this.translate.instant('table.columns.finalPpid'),
      'groups': this.translate.instant('table.columns.group')
    };
  }

  private mapWorkOrderValueTranslations(): { [key: string]: string } {
    return {
      'IN_PROGRESS': this.translate.instant('status.IN_PROGRESS'),
      'COMPLETED': this.translate.instant('status.COMPLETED'),
      'CANCELLED': this.translate.instant('status.CANCELLED'),
      'REJECTED': this.translate.instant('status.REJECTED'),
      'NO_STARTED': this.translate.instant('status.NO_STARTED'),
      'PARTIAL_DELIVERY': this.translate.instant('status.PARTIAL_DELIVERY'),
    };
  }


}
