import {Component, computed, effect, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppPageHeaderComponent} from '../../shared/components/app-page-header/app-page-header.component';
import {TranslatePipe} from '@ngx-translate/core';
import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {AppTableComponent, TableColumn, TableData} from '../../components/app-table/app-table.component';
import {Status} from '../../shared/enums/status';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {debounceTime, distinctUntilChanged} from 'rxjs/operators';
import {
  SortCriteria,
  WorkOrderFilters,
  WorkOrderHistoryItem,
  WorkOrderService
} from '../../services/work-order-service';
import {WfService} from '../../services/wf-service';
import {WebsocketTopics} from '../../shared/websocket/enums/websocket-topics';
import {AuthService} from '../../services/auth.service';
import {WebsocketService} from '../../shared/websocket/services/websocket.service';
import {Subscription} from 'rxjs';
import {
  AppFilterModalComponent,
  FilterPayload,
  SmtLine
} from '../../components/app-filter-modal/app-filter-modal.component';
import {MatDialog} from '@angular/material/dialog';
import {AppViewDetails} from '../../components/app-view-details/app-view-details';
import {PageEvent} from '@angular/material/paginator';
import {MatFormFieldModule} from '@angular/material/form-field';


import {ProgressBarModule} from 'primeng/progressbar';
import {ActionButtons} from '../../components/app-table/app-table-directives';
import {MatIconButton} from '@angular/material/button';
import {MatIcon} from '@angular/material/icon';
import {MatTooltip} from '@angular/material/tooltip';
import {AppModalWfGeneration} from '../../components/app-modal-wf-generation/app-modal-wf-generation';

@Component({
  selector: 'app-wf',
  imports: [
    AppPageHeaderComponent,
    TranslatePipe,
    AppButtonComponent,
    AppTableComponent,
    ProgressBarModule,
    MatFormFieldModule,
    ActionButtons,
    MatIconButton,
    MatIcon,
    MatTooltip,
  ],
  templateUrl: './wf.html',
  styleUrl: './wf.scss'
})
export class WfComponent implements OnInit, OnDestroy {

  public wfService = inject(WfService);
  private _authService = inject(AuthService);
  private _webSocketOptions = inject(WebsocketService);
  private subscriptions = new Subscription();
  private refreshTrigger = signal(0);
  partNumberOptions = signal<string[]>([]);

  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.WO_PRIORITY_UPDATED,
    WebsocketTopics.WO_CREATED,
    WebsocketTopics.WO_STATUS_UPDATED,
    WebsocketTopics.FEEDERlIST_CREATED,
    WebsocketTopics.FEEDERlIST_UPDATED,
    WebsocketTopics.WF_CREATED
  ];
  public workOrderService = inject(WorkOrderService);
  statusOptions: string[] = ['COMPLETED', 'IN_PROGRESS', 'CANCELLED'];

  activeTab = signal<'atuais' | 'historico'>('atuais');
  breadcrumbs = signal<BreadcrumbItem[]>([
    {label: 'Kitting'},
    {label: 'WF'},
  ]);
  currentTableColumns = computed(() =>
    this.activeTab() === 'atuais'
      ? this.tableColumnsAtuais()
      : this.tableColumnsHistorico()
  );

  onSearchChange(searchValue: string): void {
    this.searchInput.set(searchValue);
    this.pageIndex.set(0);
  }

  constructor() {
    effect(() => {
      this.activeTab();
      this.refreshTrigger();
      this.refreshTableData();
    });
  }

  private searchInput = signal('');
  searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(1000), distinctUntilChanged()),
    {initialValue: ''}
  );

  private readonly sortPropertyMap: { [key: string]: string } = {
    quantidade: 'quantity',
    priority: 'priority',
    dataAbertura: 'openedAt',
    dataFinalizacao: 'finalizedAt',
  };

  sortState = signal<SortCriteria[]>([
    {property: this.sortPropertyMap['dataAbertura'], direction: 'desc'},
  ]);
  activeFilters = signal<WorkOrderFilters>({});
  private allWfs = signal<TableData[]>([]);

  private params = computed(() => ({
    page: this.pageIndex(),
    size: this.pageSize(),
    filters: this.activeFilters(),
    sort: this.sortState(),
    keyword: this.searchTerm()
  }));

  totalItemsFromServer = signal(0);

  private refreshTableData(): void {
    const currentParams = this.params();
    this.wfService
      .getWf(currentParams.page, currentParams.size,
        currentParams.filters,
        currentParams.sort, currentParams.keyword,
      )
      .subscribe({
        next: (result) => {
          this.totalItemsFromServer.set(result.totalItems);
          this.allWfs.set(result.tableData);
          if (currentParams.keyword.length != 0) {
            this.notFoundtxt.set("Sem resultados encontrados.")
          }
        }, error: () => {
          this.allWfs.set([]);
        },
        complete: () => {
          this.wfService.loading.set(false);
        }
      })
  }

  protected notFoundtxt = signal('Sem W.O’s em andamento.');
  pageSize = signal(10);
  pageIndex = signal(0);

  tableData = computed(() => {
    if (this.isLoading()) {
      return [];
    }
    return this.allWfs();
  });

  private loadPartNumbers(): void {
    this.wfService.getPartNumbers().subscribe({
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

  private loadSmtLines(): void {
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

  ngOnInit(): void {
    this.loadPartNumbers();
    this.loadSmtLines();
    if (this._authService.isAuthenticated()) {
      this._webSocketOptions.subscribeToTopics(...this._topics);

      this.subscriptions.add(
        this._webSocketOptions
          .getTopicObservable(WebsocketTopics.WO_CREATED)
          .subscribe(newWorkOrder => {
              this.refreshTrigger.update(count => count + 1);
              this.loadPartNumbers();
              this.loadSmtLines();
            }
          )
      );
      this.subscriptions.add(
        this._webSocketOptions
          .getTopicObservable(WebsocketTopics.WO_STATUS_UPDATED)
          .subscribe(updatePayload => {
            this.refreshTrigger.update(count => count + 1);
          })
      );
      this.subscriptions.add(
        this._webSocketOptions
          .getTopicObservable(WebsocketTopics.WO_PRIORITY_UPDATED)
          .subscribe(updatePayload => {
              this.refreshTrigger.update(count => count + 1);
            }
          )
      );
      this.subscriptions.add(
        this._webSocketOptions
          .getTopicObservable(WebsocketTopics.WF_CREATED)
          .subscribe(updatePayload => {
              this.refreshTrigger.update(count => count + 1);
            }
          )
      );
      this.subscriptions.add(
        this._webSocketOptions
          .getTopicObservable(WebsocketTopics.FEEDERlIST_UPDATED)
          .subscribe(updatePayload => {
              this.refreshTrigger.update(count => count + 1);
            }
          )
      );
      this.subscriptions.add(
        this._webSocketOptions
          .getTopicObservable(WebsocketTopics.FEEDERlIST_CREATED)
          .subscribe(updatePayload => {
              this.loadPartNumbers();
              this.refreshTrigger.update(count => count + 1);
            }
          )
      );
    }
  }

  public ngOnDestroy(): void {
    this._webSocketOptions.unsubscribeFromTopics(...this._topics);
    this.subscriptions.unsubscribe();
  }

  //Filtragem

  hasActiveFilters = computed(() => {
    const filters = this.activeFilters();
    return Object.values(filters).some(value => {
      if (Array.isArray(value)) return value.length > 0;
      if (typeof value === 'object' && value !== null) return Object.values(value).some(v => v !== null);
      return value !== null;
    });
  });
  currentAppliedFilters = signal<FilterPayload | null>(null);
  readonly dialog = inject(MatDialog);
  smtLines = signal<SmtLine[]>([]);

  openFilterModal(): void {
    this.notFoundtxt.set("Sem resultados encontrados.");
    const dialogRef = this.dialog.open(AppFilterModalComponent, {
      panelClass: 'filter-modal-container',
      hasBackdrop: true,
      disableClose: true,
      data: {
        viewType: false,
        statusList: (['COMPLETED', 'IN_PROGRESS', 'CANCELLED']),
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
          startTime: result.wofilters.startTime,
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

  workOrderData = signal<TableData | null>(null);
  private rawWorkOrderHistory = signal<WorkOrderHistoryItem[]>([]);

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
  }

  navigateToView(row: TableData): void {
    // Define a ordem desejada das propriedades
    const propertyOrder = [
      'priority',
      'woSapNumber',
      'partNumber',
      'group',
      'smtLine',
      'wfStatus',
      'bomImport',
      'feederImport',
      'wfExport',
      'wfVersion'
    ];

    // Cria um objeto ordenado para exibição
    const orderedRow: TableData = {};
    propertyOrder.forEach(key => {
      if (key in row) {
        orderedRow[key] = row[key];
      }
    });

    // Adiciona propriedades não listadas na ordem
    Object.keys(row).forEach(key => {
      if (!(key in orderedRow)) {
        orderedRow[key] = row[key];
      }
    });

    this.workOrderData.set(orderedRow);
    this.rawWorkOrderHistory.set([]);

    this.wfService.getWfHistory(row['partNumber'], row['woSapNumber']).subscribe({
      next: (history) => {
        this.rawWorkOrderHistory.set(history);
        this.openViewDetails();
      },
      error: (err) => {
        console.error('Erro ao buscar histórico da WO:', err);
        this.openViewDetails();
      },
    });
  }

  isLoading = computed(() => {
    return this.wfService.loading();
  });

  openViewDetails() {
    this.dialog.open(AppViewDetails, {
      panelClass: 'large-dialog',
      data: {
        title: 'modals.viewDetails.titleWF',
        items: this.workOrderData(),
        history: this.rawWorkOrderHistory(),
        ignoredFields: ['wf', 'feederList', 'openedAt']
      },
    });
  }

  openRegisterWf(row: TableData) {
    const dialogRef = this.dialog.open(AppModalWfGeneration, {
      panelClass: 'wf-generation-dialog',
      data: {
        partNumber: row['partNumber'],
        woSap: row['woSapNumber'],
        smtLine: row['smtLine'],
      },
    });

    dialogRef.afterClosed().subscribe((generated) => {
      if (!generated) {
        return;
      }

      this.allWfs.update((rows) => rows.map((currentRow) => {
        const isCurrent =
          currentRow['partNumber'] === row['partNumber'] &&
          currentRow['woSapNumber'] === row['woSapNumber'];

        if (!isCurrent) {
          return currentRow;
        }

        return {
          ...currentRow,
          wf: true,
          wfStatus: 'COMPLETED'
        };
      }));
    });
  }

  isWfGenerated(row: TableData): boolean {
    const wfValue = row['wf'];
    const wfStatus = row['wfStatus'];

    return wfValue === true || wfValue === 'true' || wfStatus === 'COMPLETED';
  }

  canInformWf(row: TableData): boolean {
    const feederListValue = row['feederList'];
    const feederListReady =
      feederListValue === true ||
      feederListValue === 'true' ||
      feederListValue === 'Sim' ||
      feederListValue === 'SIM';

    return feederListReady && !this.isWfGenerated(row);
  }

  tableColumnsAtuais = signal<TableColumn[]>([
    {key: 'priority', label: 'table.columns.wfPriority', type: 'no-edited'},
    {key: 'woSapNumber', label: 'table.columns.woSap', type: 'text'},
    {key: 'partNumber', label: 'table.columns.partNumber', type: 'text'},
    {key: 'group', label: 'table.columns.group', type: 'text'},
    {key: 'smtLine', label: 'table.columns.smtLine', type: 'text'},
    {key: 'feederList', label: 'table.columns.feederList', type: 'icon-check-circle'},
    {key: 'wf', label: 'table.columns.wf', type: 'icon-check-circle'},
    {key: 'wfStatus', label: 'table.columns.wfStatus', type: Status},
    {key: 'actions', label: 'table.columns.actions', type: 'action'},

  ]);
  tableColumnsHistorico = signal<TableColumn[]>([
    {key: 'workOrder', label: 'table.columns.workOrder', type: 'text'},
    {key: 'woSap', label: 'table.columns.woSap', type: 'text'},
    {key: 'partNumber', label: 'table.columns.partNumber', type: 'text'},
    {key: 'linhaSmt', label: 'table.columns.smtLine', type: 'text'},
    {key: 'dataAbertura', label: 'table.columns.openingDate', type: 'date', sortable: true},
    {key: 'status', label: 'table.columns.statusChangeOver', type: Status},
    {key: 'actions', label: 'table.columns.actions', type: 'action'},
  ]);
}
