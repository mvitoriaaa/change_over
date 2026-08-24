import {Component, computed, effect, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {AppSearchbarComponent} from '../../components/app-searchbar/app-searchbar.component';
import {
  AppFilterModalComponent,
  FilterPayload,
  SmtLine
} from '../../components/app-filter-modal/app-filter-modal.component';
import {MatDialog} from '@angular/material/dialog';
import {AppTableComponent, TableColumn, TableData} from '../../components/app-table/app-table.component';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {debounceTime, distinctUntilChanged} from 'rxjs/operators';
import {SortCriteria, WorkOrderHistoryItem} from '../../services/work-order-service';
import {TrItemsFilters, WarehouseService} from '../../services/warehouse-service';
import {AppViewDetails} from '../../components/app-view-details/app-view-details';
import {Status} from '../../shared/enums/status';
import {ProgressBarModule} from 'primeng/progressbar';
import {ToastModule} from 'primeng/toast';
import {WebsocketTopics} from '../../shared/websocket/enums/websocket-topics';
import {AuthService} from '../../services/auth.service';
import {WebsocketService} from '../../shared/websocket/services/websocket.service';
import {Subscription} from 'rxjs';
import {NotificationService} from '../../services/notification-service';
import {AppModalDelivery} from '../../components/app-modal-delivery/app-modal-delivery';
import {PageEvent} from '@angular/material/paginator';
import {ActionButtons} from '../../components/app-table/app-table-directives';
import {MatIcon} from '@angular/material/icon';
import {MatIconButton} from '@angular/material/button';
import {MatTooltip} from '@angular/material/tooltip';
import {websocketBodyTrItem} from '../../shared/websocket/interfaces/websocket-messages';
import {AppTitleComponent} from '../../components/app-tittle/app-title.component';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

@Component({
  selector: 'app-warehouse',
  imports: [
    AppButtonComponent,
    AppSearchbarComponent,
    AppTableComponent,
    ProgressBarModule,
    ToastModule,
    AppModalDelivery,
    ActionButtons,
    MatIcon,
    MatIconButton,
    MatTooltip,
    AppTitleComponent,
    TranslatePipe,
  ],
  templateUrl: './warehouse.html',
  styleUrl: './warehouse.scss'
})
export class Warehouse implements OnInit, OnDestroy {
  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.TR_ITEM,
    WebsocketTopics.TR_ITEM_CREATED,
    WebsocketTopics.TR_ITEM_STARTED,
    WebsocketTopics.TR_ITEM_DELIVERED,
    WebsocketTopics.WO_CREATED,
    WebsocketTopics.WO_PRIORITY_UPDATED
  ];

  constructor() {
    this.loadPartNumbers();
    this.loadSmtLines();
    effect(() => {
      this.activeTab();
      this.params();
      this.refreshTrigger();
      this.getTableData();
    });
  }

  ngOnInit(): void {
    if (this.authService.isAuthenticated()) {
      this.websocketService.subscribeToTopics(...this._topics);

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.TR_ITEM)
          .subscribe(newTr => {
              this.processTrItem(newTr);
            }
          )
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.TR_ITEM_CREATED)
          .subscribe(newTr => {
              this.processTrItem(newTr);
            }
          )
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.TR_ITEM_STARTED)
          .subscribe(newTr => {
              this.processTrItem(newTr);
            }
          )
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.TR_ITEM_DELIVERED)
          .subscribe(newTr => {
              this.processTrItem(newTr);
            }
          )
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.WO_PRIORITY_UPDATED)
          .subscribe(() => {
              this.toastService.showSuccess(this._translate.instant('warehouse.toast.priorityUpdated'));
              this.refreshTrigger.update(count => count + 1);
              this.loadPartNumbers();
              this.loadSmtLines();
            }
          )
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.WO_CREATED)
          .subscribe(() => {
              this.toastService.showSuccess(this._translate.instant('warehouse.toast.woCreated'));
              this.refreshTrigger.update(count => count + 1);
              this.loadPartNumbers();
              this.loadSmtLines();
            }
          )
      );
    }
  }

  private processTrItem(newTr: websocketBodyTrItem): void {
    this.toastService.showSuccess(newTr.message);
    this.refreshTrigger.update(count => count + 1);
    this.loadPartNumbers();
    this.loadSmtLines();
  }

  ngOnDestroy(): void {
    this.websocketService.unsubscribeFromTopics(...this._topics);
    this.subscriptions.unsubscribe();
  }

  private params = computed(() => ({
    page: this.pageIndex(),
    size: this.pageSize(),
    filters: this.activeFilters(),
    sort: this.sortState(),
    keyword: this.searchTerm()
  }));

  private hasToken(): boolean {
    return !!localStorage.getItem(this.tokenKey);
  }
  readonly dialog = inject(MatDialog);
  private warehouseService = inject(WarehouseService)
  private authService = inject(AuthService);
  private websocketService = inject(WebsocketService);
  private toastService = inject(NotificationService);
  private readonly _translate: TranslateService = inject(TranslateService);
  readonly title = "Warehouse"

  private readonly sortPropertyMap: { [key: string]: string } = {
    priority: 'woPriority'
  };

  private subscriptions = new Subscription();
  private readonly tokenKey = 'authToken';
  public isAuthenticated = signal<boolean>(this.hasToken());
  private allTrs = signal<TableData[]>([]);
  private refreshTrigger = signal(0);
  private searchInput = signal('');
  private trHistory = signal<WorkOrderHistoryItem[]>([]);
  activeTab = signal<'atual' | 'historico'>('atual');
  historyLoading = signal(false);
  pageSize = signal(10);
  pageIndex = signal(0);

  activeFilters = signal<TrItemsFilters>({});

  trData = signal<TableData | null>(null);
  partNumberOptions = signal<string[]>([]);
  currentAppliedFilters = signal<FilterPayload | null>(null);
  smtLines = signal<SmtLine[]>([]);
  isDeliveryModalVisible = signal(false);
  conflictingPriority = signal(0);
  sortState = signal<SortCriteria[]>([]);

  totalItemsFromServer = signal(0);
  isLoading = signal(false);
  protected notFoundtxt = signal("");

  tableData = computed(() => {
    return this.allTrs();
  });

  tableColumnsAtual = signal<TableColumn[]>([
    {key: 'trNumber', label: 'TR', type: 'text'},
    {key: 'workOrderSAP', label: 'W.O SAP', type: 'text'},
    {key: 'partNumber', label: 'Part Number', type: 'text'},
    {key: 'smtLine', label: 'Linha SMT', type: 'text'},
    {key: 'priority', label: 'Prioridade', type: 'no-edited', sortable: true},
    {key: 'wfGenerated', label: 'W.F Gerada', type: 'icon-check-circle'},
    {key: 'delivery', label: 'Entrega', type: 'action'},
    {key: 'status', label: 'Status Separação', type: Status},
    {key: 'actions', label: 'Ações', type: 'action'},
  ]);

  tableColumnsHistorico = signal<TableColumn[]>([
    {key: 'trNumber', label: 'TR', type: 'text'},
    {key: 'workOrderSAP', label: 'W.O SAP', type: 'text'},
    {key: 'partNumber', label: 'Part Number', type: 'text'},
    {key: 'smtLine', label: 'Linha SMT', type: 'text'},
    {key: 'priority', label: 'Prioridade', type: 'no-edited', sortable: true},
    {key: 'wfGenerated', label: 'W.F Gerada', type: 'icon-check-circle'},
    {key: 'status', label: 'Status Separação', type: Status},
    {key: 'actions', label: 'Ações', type: 'action'},
  ]);

  onSearchChange(searchValue: string): void {
    this.searchInput.set(searchValue);
    this.pageIndex.set(0);
  }

  hasActiveFilters = computed(() => {
    const filters = this.activeFilters();
    return Object.values(filters).some(value => {
      if (Array.isArray(value)) return value.length > 0;
      if (typeof value === 'object' && value !== null) return Object.values(value).some(v => v !== null);
      return value !== null;
    });
  });

  currentTableColumns = computed(() =>
    this.activeTab() === 'atual'
      ? this.tableColumnsAtual()
      : this.tableColumnsHistorico()
  );

  private getTableData(): void {
    const currentParams = this.params();
    this.isLoading.set(true);
    this.allTrs.set([])

    this.warehouseService
      .getTrs(
        currentParams.page,
        currentParams.size,
        currentParams.filters,
        this.activeTab(),
        currentParams.sort,
        currentParams.keyword
      )
      .subscribe({
        next: (result) => {
          this.totalItemsFromServer.set(result.totalItems);
          this.allTrs.set(result.tableData)

          if (!this.hasActiveFilters() && this.searchInput().length === 0) {
            if (this.activeTab() === 'atual') {
              this.notFoundtxt.set(this._translate.instant('warehouse.notFound.currentDot'))
            } else {
              this.notFoundtxt.set(this._translate.instant('warehouse.notFound.history'))
            }
          } else {
            this.notFoundtxt.set(this._translate.instant('warehouse.notFound.search'))
          }
        },
        error: (error) => {
          console.error('Erro ao buscar TRs:', error);
          this.allTrs.set([]);
        },
        complete: () => {
          this.isLoading.set(false);
        }
      })
  }

  openFilterModal(): void {
    const dialogRef = this.dialog.open(AppFilterModalComponent, {
      panelClass: 'filter-modal-container',
      hasBackdrop: true,
      disableClose: true,
      data: {
        viewType: false,
        statusList: (['IN_PROGRESS', 'CANCELLED', 'NO_STARTED', 'COMPLETED', 'PARTIAL_DELIVERY']),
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

  selectTab(tab: 'atual' | 'historico'): void {
    this.activeTab.set(tab);
    this.pageIndex.set(0);
  }

  searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(300), distinctUntilChanged()),
    {initialValue: ''},
  );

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

  onSortChanged(sortEvent: { key: string; direction: string }): void {
    const property = this.sortPropertyMap[sortEvent.key];
    if (!property) return;

    this.sortState.update(() => {
      if (sortEvent.direction === 'clear') {
        return [];
      }

      return [
        {property, direction: sortEvent.direction}
      ];
    });
  }

  onTableAction(event: { action: string; row: TableData }): void {
    let data: TableData = {
      "workOrder": event.row['workOrderNumber'],
      "woSapNumber": event.row['workOrderSAP'],
      "trNumber": event.row['trNumber'],
      "partNumber": event.row['partNumber'],
      "smtLine": event.row['smtLine'],
      "priority": event.row['priority'],
      "dataCarregamento": event.row['creationDate'],
      "wfGenerated": event.row['wfGenerated'] == true ? "Sim" : "Não",
      "status": event.row['status'],
    }

    this.trHistory.set([]);
    this.historyLoading.set(true);

    this.warehouseService.getTrtHistory(event.row['workOrderSAP']).subscribe({
      next: (history) => {
        this.trHistory.set(history);
        this.historyLoading.set(false);
        this.openViewDetails();
      },
      error: (err) => {
        console.error('Erro ao buscar histórico da Tr:', err);
        this.historyLoading.set(false);
      },
    });

    this.trData.set(data);
  }

  openViewDetails(): void {
    const dialogRef = this.dialog.open(AppViewDetails, {

      panelClass: 'large-dialog',
      data: {
        title: 'Visualização de Separação',
        items: this.trData(),
        history: this.trHistory(),
        loading: this.historyLoading(),
        ignoredFields: []
      },
    });
    dialogRef.afterClosed()
  }

  loadPartNumbers(): void {
    this.warehouseService.getPartNumbers().subscribe({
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
    this.warehouseService.getSmtLines().subscribe({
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

  handleDeliveryModalClose(): void {
    this.isDeliveryModalVisible.set(false);
  }

  handleDeliveryModalConfirm(result: { deliveryPercentage: number, justification: string } | null): void {
    this.isDeliveryModalVisible.set(false);

    if (result) {

      let resultado = result.deliveryPercentage + this.trData()?.['percentageSeparation'];

      if (resultado > 100) {
        this.toastService.showWarning(this._translate.instant('warehouse.toast.exceedsLimit'))
        return
      }

      let data = {
        id: this.trData()?.['id'],
        deliveryPercentage: result['deliveryPercentage'],
        justification: result['justification'],
      }
      this.warehouseService.delivery(data)
        .subscribe({
          next: () => {
            this.toastService.showSuccess(this._translate.instant('warehouse.toast.deliverySuccess'));
            this.refreshTrigger.update(count => count + 1);
          },
          error: (err) => {
            console.error('Erro ao realizar entrega:', err);
            this.toastService.showError(this._translate.instant('warehouse.toast.deliveryError'));
          }
        });
    }
  }

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
  }

  handleDeliveryAction(row: any) {
    let data: TableData = {
      "id": row['id'],
      "percentageSeparation": row['percentageSeparation'],
      "workOrder": row['workOrderNumber'],
      "woSapNumber": row['workOrderSAP'],
      "trNumber": row['trNumber'],
      "partNumber": row['partNumber'],
      "smtLine": row['smtLine'],
      "priority": row['priority'],
      "dataCarregamento": row['creationDate'],
      "wfGenerated": row['wfGenerated'] == true ? "Sim" : "Não",
      "status": row['status'],
    }
    this.trData.set(data);
    this.isDeliveryModalVisible.set(true);
  }
}
