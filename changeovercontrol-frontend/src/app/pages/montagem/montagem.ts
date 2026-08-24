import {ChangeDetectionStrategy, Component, computed, effect, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {CommonModule, DatePipe} from '@angular/common';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {MatDialog} from '@angular/material/dialog';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {debounceTime, distinctUntilChanged} from 'rxjs/operators';
import {Subscription} from 'rxjs';

// Services
import {NotificationService} from '../../services/notification-service';
import {AuthService} from '../../services/auth.service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {WebsocketService} from '../../shared/websocket/services/websocket.service';
import {WebsocketTopics} from '../../shared/websocket/enums/websocket-topics';
import {
  AssemblyFinishRequestDTO,
  AssemblyViewResponseDTO,
  HistoryItem,
  MontagemService
} from '../../services/montagem-service';
import {dataManaus} from '../../services/checklist/checklist-execution-service';

// Components
import {AppPageHeaderComponent} from '../../shared/components/app-page-header/app-page-header.component';
import {BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {AppTableComponent, TableColumn, TableData} from '../../components/app-table/app-table.component';
import {AppFilterModalComponent} from '../../components/app-filter-modal/app-filter-modal.component';
import {AppViewDetails} from '../../components/app-view-details/app-view-details';
import {
  AppModalReorderConfirmComponent
} from '../../components/app-modal-reorder-confirm/app-modal-reorder-confirm.component';
import {AppModalMontagem} from '../../components/app-modal-montagem/app-modal-montagem';
import {AppModalPriorityWarningComponent} from '../../components/app-modal-priority-warning/app-modal-priority-warning';
import {ActionButtons} from '../../components/app-table/app-table-directives';

// Enums
import {Status} from '../../shared/enums/status';

// Material
import {MatIconModule} from '@angular/material/icon';

// ========== INTERFACES ==========
export interface SortDefinition {
  key: string;
  direction: 'asc' | 'desc';
}

@Component({
  selector: 'app-montagem',
  standalone: true,
  imports: [
    CommonModule,
    AppPageHeaderComponent,
    AppTableComponent,
    MatProgressSpinnerModule,
    AppButtonComponent,
    AppModalReorderConfirmComponent,
    AppModalPriorityWarningComponent,
    ActionButtons,
    MatIconModule,
    TranslatePipe,
  ],
  templateUrl: './montagem.html',
  styleUrl: './montagem.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [DatePipe]
})
export class MontagemComponent implements OnInit, OnDestroy {

  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.ASSEMBLY_STARTED,
    WebsocketTopics.ASSEMBLY_FINISHED,
    WebsocketTopics.ASSEMBLY_STATUS_UPDATED,
    WebsocketTopics.WO_PRIORITY_UPDATED,
    WebsocketTopics.WO_STATUS_UPDATED,
    WebsocketTopics.WO_CREATED,
    WebsocketTopics.ASSEMBLY_PAUSED,
    WebsocketTopics.ASSEMBLY_RESUMED
  ];

  // ========== DEPENDENCY INJECTION ==========
  private readonly montagemService = inject(MontagemService);
  private readonly dialog = inject(MatDialog);
  private readonly toastService = inject(NotificationService);
  private readonly authService = inject(AuthService);
  private readonly websocketService = inject(WebsocketService);
  private readonly translate = inject(TranslateService);


  // ========== SUBSCRIPTIONS ==========
  private readonly subscriptions = new Subscription();

  // ========== TIMER MANAGEMENT ==========
  private timeUpdateTrigger = signal(0);
  private timerInterval: any;

  // ========== STATE SIGNALS ==========
  // Tab & Pagination
  readonly activeTab = signal<'atual' | 'historico' | 'dashboard'>('atual');
  readonly pageSize = signal(10);
  readonly pageIndex = signal(0);

  // Filters & Sorting
  readonly activeFilters = signal<Record<string, any>>({});
  readonly currentSort = signal<SortDefinition | null>(null);
  readonly currentAppliedFilters = signal<Record<string, any> | null>(null);

  // Date Range
  readonly currentDateRange = signal<{ startDate: string | null; endDate: string | null }>({
    startDate: null,
    endDate: null
  });

  // Modal States
  readonly isConfirmModalVisible = signal(false);
  readonly isPriorityWarningModalVisible = signal(false);
  readonly isJustificationModalVisible = signal(false);
  readonly higherPriorityItems = signal<TableData[]>([]);
  selectedWo: TableData | null = null; // 🔄 SUGESTÃO: Converter para signal

  // Data
  readonly assemblyData = signal<TableData | null>(null);
  private readonly allMontagens = signal<TableData[]>([]);
  private readonly refreshTrigger = signal(0);
  private readonly rawAssemblyHistory = signal<HistoryItem[]>([]);
  private readonly historyLoading = signal(false);

  // Options
  readonly partNumberOptions = signal<string[]>([]);
  readonly smtLineOptions = signal<string[]>([]);
  readonly smtLines = signal<any[]>([]);

  // Search
  private readonly searchInput = signal('');
  readonly searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(300), distinctUntilChanged()),
    {initialValue: ''}
  );

  // Loading
  readonly isLoading = this.montagemService.loading;

  // ========== UI CONFIGURATION ==========
  readonly breadcrumbs = signal<BreadcrumbItem[]>([
    {label: 'Kitting'},
    {label: 'Montagem'}
  ]);

  readonly tableColumnsAtual = signal<TableColumn[]>([
    {key: 'priority', label: 'Prioridade', type: 'no-edited', sortable: false},
    {key: 'woSap', label: 'W.O SAP', type: 'text'},
    {key: 'partNumber', label: 'Part Number', type: 'text'},
    {key: 'smtLine', label: 'Linha SMT', type: 'text'},
    {key: 'materialTableDisplay', label: 'Material Recebido', type: 'icon-check-circle'},
    {key: 'statusMontagem', label: 'Status Montagem', type: Status},
    {key: 'startTime', label: 'Início Montagem', type: 'date'},
    {key: 'elapsedTime', label: 'Tempo Montagem', type: 'text'},
    {key: 'assemblyPercentage', label: '% DoubleChecking', type: 'text'},
    {key: 'startStopActions', label: 'Iniciar/Encerrar', type: 'action'},
    {key: 'detailsActions', label: 'Ações', type: 'action'}
  ]);


  // Computed para params - similar ao warehouse
  private params = computed(() => ({
    filters: this.activeFilters(),
    tab: this.activeTab(),
    sort: this.currentSort(),
    page: this.pageIndex(),
    pageSize: this.pageSize(),
  }));

  currentTableColumns = computed(() => this.tableColumnsAtual());

  // --- Computed Properties ---
  activeSortForTable = computed<Record<string, 'asc' | 'desc'> | undefined>(() => {
    const sort = this.currentSort();
    if (!sort) return undefined;
    return {[sort.key]: sort.direction};
  });

  hasActiveFilters = computed<boolean>(() => {
    const filters = this.activeFilters();
    return Object.keys(filters).some(key => filters[key] !== null && filters[key] !== undefined && filters[key] !== '');
  });

  emptyStateImage = computed<string>(() => 'assets/nao-encontrado.png');

  emptyStateTitle = computed<string>(() => {
    const tab = this.activeTab();
    if (tab === 'dashboard') {
      return 'Módulo em desenvolvimento.';
    }
    return tab === 'atual' ? 'Sem W.O\'s em andamento' : 'Nenhuma montagem no histórico';
  });

  // Filtragem
  filteredData = computed(() => {
    return this.allMontagens();
  });

  totalItems = computed(() => {
    const tab = this.activeTab();
    if (tab === 'dashboard') {
      return 0;
    }
    return this.filteredData().length;
  });

  // ===== CORREÇÃO: Computed com dependência explícita do timeUpdateTrigger =====
  tableData = computed(() => {
    // Forçar recálculo quando timeUpdateTrigger mudar
    this.timeUpdateTrigger();

    const data = this.allMontagens();
    // const now = Date.now();
    const now = dataManaus().getTime();

    return data.map(row => {
      if (row['_originalStatus'] === 'IN_PROGRESS' && row['startTime']) {
        const start = new Date(row['startTime']).getTime();
        const diffMs = Math.max(0, now - start);
        const diffMinutes = Math.floor(diffMs / 60000);
        const hours = Math.floor(diffMinutes / 60);
        const mins = diffMinutes % 60;
        const elapsedTimeStr = `${String(hours).padStart(2, '0')}:${String(mins).padStart(2, '0')}`;
        const standard = 240;
        const timePercentage = Math.floor((diffMinutes / standard) * 100);

        let rowClass = 'montagem-row-green';
        if (timePercentage >= 80) rowClass = 'montagem-row-red';
        else if (timePercentage >= 50) rowClass = 'montagem-row-orange';

        return {
          ...row,
          elapsedTime: elapsedTimeStr,
          _rowClass: rowClass
        };
      }
      return row;
    });
  });

  // --- Lifecycle ---
  constructor() {
    // Effect para carregar dados quando parâmetros mudarem
    effect(() => {
      this.activeTab();
      this.params();
      this.refreshTrigger();
      this.getTableData();
    }, {allowSignalWrites: true});
  }

  ngOnInit(): void {
    // ===== CORREÇÃO: Timer com incremento do trigger =====
    this.timerInterval = setInterval(() => {
      // Incrementar o trigger para forçar recálculo do computed
      this.timeUpdateTrigger.update(v => v + 1);
    }, 60000); // A cada 60 segundos

    if (this.authService.isAuthenticated()) {
      this.websocketService.subscribeToTopics(...this._topics);

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.WO_CREATED)
          .subscribe(newEvent => {
            this.refreshTrigger.update(count => count + 1);
          })
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.WO_STATUS_UPDATED)
          .subscribe(updatePayload => {
            this.refreshTrigger.update(count => count + 1);
          })
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.WO_PRIORITY_UPDATED)
          .subscribe(updatePayload => {
            this.refreshTrigger.update(count => count + 1);
          })
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.ASSEMBLY_STARTED)
          .subscribe(assemblyStartedEvent => {
            this.toastService.showSuccess(this.translate.instant('montagem.toast.started', { wo: assemblyStartedEvent.workOrder.woSapNumber || 'WO' }));
            this.refreshTrigger.update(count => count + 1);
          })
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.ASSEMBLY_PAUSED)
          .subscribe(assemblyStartedEvent => {
            this.toastService.showSuccess(this.translate.instant('montagem.toast.paused', { wo: assemblyStartedEvent.workOrder.woSapNumber || 'WO' }));
            this.refreshTrigger.update(count => count + 1);
          })
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.ASSEMBLY_RESUMED)
          .subscribe(assemblyStartedEvent => {
            this.toastService.showSuccess(this.translate.instant('montagem.toast.resumed', { wo: assemblyStartedEvent.workOrder.woSapNumber || 'WO' }));
            this.refreshTrigger.update(count => count + 1);
          })
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.ASSEMBLY_FINISHED)
          .subscribe(assemblyFinishedEvent => {
            this.toastService.showSuccess(this.translate.instant('montagem.toast.finished', { wo: assemblyFinishedEvent.workOrder.woSapNumber || 'WO' }));
            this.refreshTrigger.update(count => count + 1);
          })
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.ASSEMBLY_MATERIAL_UPDATED)
          .subscribe(assemblyMaterialEvent => {
            this.toastService.showInfo(this.translate.instant('montagem.toast.materialUpdated', { wo: assemblyMaterialEvent.workOrder.woSapNumber || 'WO' }));
            this.refreshTrigger.update(count => count + 1);
          })
      );
    }

    this.loadPartNumbersAndSmtLines();
  }

  ngOnDestroy(): void {
    // ===== CORREÇÃO: Limpar o interval =====
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
      this.timerInterval = null;
    }

    this.websocketService.unsubscribeFromTopics(...this._topics);
    this.subscriptions.unsubscribe();
  }

  // --- Lógica de Negócio ---

  private calculateTimeMetrics(assembly: AssemblyViewResponseDTO, now: number) {
    if (assembly.assemblyStatus === 'NO_STARTED' || !assembly.startTime) {
      return {elapsedTimeStr: '-', rowColorClass: ''};
    }

    const start = new Date(assembly.startTime).getTime();
    const end = assembly.endTime ? new Date(assembly.endTime).getTime() : now;

    const diffMinutes = Math.floor(Math.max(0, end - start) / 60000);
    const hours = Math.floor(diffMinutes / 60);
    const mins = diffMinutes % 60;
    const elapsedTimeStr = `${String(hours).padStart(2, '0')}:${String(mins).padStart(2, '0')}`;

    const standard = assembly.standardCycleTime || 240;
    const timePercentage = Math.floor((diffMinutes / standard) * 100);

    let rowColorClass = '';
    if (timePercentage < 50) {
      rowColorClass = 'montagem-row-green';
    } else if (timePercentage < 80) {
      rowColorClass = 'montagem-row-orange';
    } else {
      rowColorClass = 'montagem-row-red';
    }

    return {elapsedTimeStr, rowColorClass};
  }

  getRowClass = (row: TableData): string => {
    return row['_rowClass'] as string || '';
  };

  private mapStatusToEnum(statusStr: string): Status {
    switch (statusStr) {
      case 'IN_PROGRESS':
        return Status.IN_PROGRESS;
      case 'COMPLETED':
        return Status.COMPLETED;
      case 'NO_STARTED':
        return Status.NO_STARTED;
      default:
        return Status.DEFAULT;
    }
  }

  // --- Handlers dos Botões ---
  handleStartAction(row: TableData): void {
    const currentPriority = row['priority'] as number;
    const allCurrentWOs = this.filteredData();

    const higherPriorityWOs = allCurrentWOs.filter(wo =>
      wo['priority'] < currentPriority &&
      wo['_originalStatus'] === 'NO_STARTED' &&
      wo['id'] !== row['id']
    );

    if (higherPriorityWOs.length > 0) {
      this.selectedWo = row;
      this.higherPriorityItems.set(higherPriorityWOs);
      this.isPriorityWarningModalVisible.set(true);
    } else {
      this.startAssembly(row);
    }
  }

  private startAssembly(row: TableData): void {
    const user = this.authService.getUserName() || 'system';
    const requestPayload = {
      workOrderId: row['id'] as number,
      startedBy: user
    };

    this.montagemService.startAssembly(requestPayload).subscribe({
      next: (response) => {
        this.toastService.showSuccess(this.translate.instant('montagem.toast.startedSuccess'));
        this.refreshTrigger.update(count => count + 1);
      },
      error: (error) => {
        // Tratar erro específico de separação não concluída
        if (error.status === 400 && error.error?.message?.includes('Separação')) {
          this.toastService.showError(this.translate.instant('montagem.toast.separationIncomplete'));
        } else {
          this.toastService.showError(this.translate.instant('montagem.toast.startError'));
        }
      }
    });
  }

  handleStopAction(row: TableData): void {
    this.selectedWo = row;
    this.openJustificationModal();
  }

  // --- Handlers dos Modais ---
  handlePriorityWarningClose(result: string | null | boolean): void {
    this.isPriorityWarningModalVisible.set(false);

    const confirmed = result === true || result === 'confirm' || result === 'confirmed';

    if (confirmed && this.selectedWo) {
      this.startAssembly(this.selectedWo);
    }

    this.selectedWo = null;
    this.higherPriorityItems.set([]);
  }

  handleConfirmModalConfirm(confirmed: boolean): void {
    this.isConfirmModalVisible.set(false);

    if (confirmed && this.selectedWo) {
      const user = this.authService.getUserName() || 'system';
      const requestPayload = {
        workOrderId: this.selectedWo['id'] as number,
        startedBy: user
      };

      this.montagemService.startAssembly(requestPayload).subscribe({
        next: (response) => {
          this.toastService.showSuccess(this.translate.instant('montagem.toast.startedSuccess'));
        },
      });
    }

    this.selectedWo = null;
    this.higherPriorityItems.set([]);
  }

  openJustificationModal(): void {
    const dialogRef = this.dialog.open(AppModalMontagem, {
      panelClass: 'app-modal-montagem-container',
      hasBackdrop: true,
      disableClose: true
    });

    dialogRef.afterClosed().subscribe((result: number | null) => {
      if (typeof result === 'number' && result !== null && this.selectedWo) {
        this.finalizarMontagem(this.selectedWo['id'] as number, result);
      }
      this.selectedWo = null;
    });
  }

  private finalizarMontagem(id: number, percentage: number): void {
    const user = this.authService.getUserName() || 'user';

    const requestPayload: AssemblyFinishRequestDTO = {
      assemblyId: id,
      finishedBy: user,
      justification: null,
      doubleCheckPercentage: percentage
    }

    this.montagemService.finishAssembly(requestPayload).subscribe({
      next: () => {
        this.toastService.showSuccess(this.translate.instant('montagem.toast.finishedSuccess'));
        this.refreshTrigger.update(count => count + 1);
      },
      error: (error) => {
        console.error('Erro ao finalizar montagem:', error);
        this.toastService.showError(this.translate.instant('montagem.toast.finishError'));
      }
    });
  }

  // --- Data Loading ---
  private getTableData(): void {
    const tab = this.activeTab();
    const {page, pageSize, filters} = this.params();
    const {startDate, endDate} = this.currentDateRange();
    const finalFilters = {...filters};
    if (this.searchTerm().trim()) {
      finalFilters['search'] = this.searchTerm().trim();
    }

    const request$ = tab === 'historico'
      ? this.montagemService.getMontagemsHistorico(finalFilters, startDate, endDate, page, pageSize)
      : this.montagemService.getMontagemsAtivas(finalFilters, page, pageSize);

    request$.subscribe({
      next: (response) => {
        const mappedData = this.mapAssembliesToTableData(response.content);
        this.allMontagens.set(mappedData);
      },
      error: () => this.allMontagens.set([])
    });
  }

  private mapAssembliesToTableData(assemblies: AssemblyViewResponseDTO[]): TableData[] {
    const now = dataManaus().getTime();

    return assemblies.map(assembly => {
      let materialPercentage = 0;
      if (typeof assembly.materialReceivedPercentage === 'string') {
        materialPercentage = parseInt(assembly.materialReceivedPercentage.replace('%', ''), 10) || 0;
      } else {
        materialPercentage = (assembly.materialReceivedPercentage as any) || 0;
      }
      const metrics = this.calculateTimeMetrics(assembly, now);
      const visualStatus = this.mapStatusToEnum(assembly.assemblyStatus);

      let displayDoubleCheck = '-';
      if (assembly.assemblyStatus === 'COMPLETED') {
        const percentage = assembly.doubleCheckPercentage;
        if (typeof percentage === 'number' && percentage !== null) {
          displayDoubleCheck = `${percentage}%`;
        }
      }

      const row: TableData = {
        id: assembly.workOrder.id,
        priority: assembly.workOrder.priority ?? null,
        workOrder: assembly.workOrder.woNumber,
        woSap: assembly.workOrder.woSapNumber || (assembly.workOrder.woNumber ? assembly.workOrder.woNumber.replace('WO-', '') : '-'),
        partNumber: assembly.workOrder.partNumber,
        smtLine: assembly.workOrder.smtLine,
        materialReceived: materialPercentage,
        separationCompleted: assembly.separationCompleted,
        materialTableDisplay: materialPercentage > 0 ? 'Sim' : '-',
        statusMontagem: visualStatus,
        startTime: assembly.startTime,
        elapsedTime: metrics.elapsedTimeStr,
        assemblyPercentage: displayDoubleCheck,
        startStopActions: '',
        detailsActions: [{type: 'view', icon: 'visibility', tooltip: 'Ver Detalhes'}],
        _rowClass: metrics.rowColorClass,
        _originalStatus: assembly.assemblyStatus
      };

      return row;
    }).sort((a, b) => {
      const pA = (a['priority'] === 0 || a['priority'] === null) ? null : a['priority'];
      const pB = (b['priority'] === 0 || b['priority'] === null) ? null : b['priority'];

      if (pA !== null && pB === null) return -1;
      if (pA === null && pB !== null) return 1;
      if (pA !== null && pB !== null) {
        if (pA !== pB) {
          return pA - pB;
        }
        return Number(b['id']) - Number(a['id']);
      }
      return Number(b['id']) - Number(a['id']);
    });
  }


  onTableAction(event: { action: string; row: TableData }): void {
    const propertyOrder = [
      'workOrder',
      'woSap',
      'partNumber',
      'quantidade',
      'dataAbertura',
      'smtLine',
      'priority',
      'statusMontagem',
      'startTime',
      'elapsedTime',
      'assemblyPercentage'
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

    this.assemblyData.set(orderedRow);
    this.rawAssemblyHistory.set([]);

    this.montagemService.getAssemblyHistory(event.row['id']).subscribe({
      next: (history) => {
        this.rawAssemblyHistory.set(history);
        this.openViewDetails();
      },
      error: (err) => {
        console.error('Erro ao buscar histórico da montagem:', err);
      },
    });
  }


  // --- Auxiliary Methods ---
  private loadPartNumbersAndSmtLines(): void {
    // Part Numbers
    this.montagemService.getPartNumbers().subscribe({
      next: (data) => {
        this.partNumberOptions.set(data.map(i => i.partNumber));
      },
      error: (error) => {
        this.partNumberOptions.set([]);
      }
    });

    // SMT Lines
    this.montagemService.getSmtLines().subscribe({
      next: (data) => {
        const smtLinesList = data.map(i => i.smtLine);
        this.smtLineOptions.set(smtLinesList);
        const smtTasks = data.map((item, index) => ({
          id: (index + 1).toString(),
          name: item.smtLine,
          completed: false
        }));
        this.smtLines.set(smtTasks);
      },
      error: (error) => {
        this.smtLineOptions.set([]);
        this.smtLines.set([]);
      }
    });
  }

  selectTab(tab: 'atual' | 'historico' | 'dashboard') {
    this.activeTab.set(tab);
    this.pageIndex.set(0);
  }

  onSearchChange(searchValue: string): void {
    this.searchInput.set(searchValue);
    this.pageIndex.set(0);
  }

  onPageChange(e: any) {
    this.pageIndex.set(e.pageIndex);
    this.pageSize.set(e.pageSize);
  }

  onSortChanged(sortEvent: any): void {
    const direction = (sortEvent?.direction === 'asc' || sortEvent?.direction === 'desc')
      ? sortEvent.direction
      : null;

    if (sortEvent?.key && direction) {
      this.currentSort.set({key: sortEvent.key, direction: direction as 'asc' | 'desc'});
    } else {
      this.currentSort.set(null);
    }
    this.pageIndex.set(0);
    this.refreshTrigger.update(c => c + 1);
  }

  openFilterModal(): void {
    const dialogRef = this.dialog.open(AppFilterModalComponent, {
      panelClass: 'filter-modal-container',
      data: {
        viewType: false,
        statusList: (['NO_STARTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED']),
        partNumbers: this.partNumberOptions(),
        smtLines: this.smtLines(),
        currentFilters: this.currentAppliedFilters()
      }
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result?.wofilters) {
        if (result.wofilters.statuses) {
          result.wofilters.statuses = result.wofilters.statuses.map((s: string) => s.trim());
        }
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
    const labels = this.mapAssemblyLabels();
    const valueTranslations = this.mapAssemblyValueTranslations();

    const dialogRef = this.dialog.open(AppViewDetails, {
      panelClass: 'large-dialog',
      data: {
        title: this.translate.instant('modals.viewDetails.titleAssembly'),
        labels: labels,
        valueTranslations: valueTranslations,
        items: this.assemblyData(),
        history: this.rawAssemblyHistory(),
        loading: this.historyLoading(),
        ignoredFields: ['_rowClass', '_originalStatus', 'detailsActions', 'startStopActions']
      }
    });

    dialogRef.afterClosed().subscribe(() => {
      this.assemblyData.set(null);
      this.rawAssemblyHistory.set([]);
      this.historyLoading.set(false);
    });
  }

  private mapAssemblyValueTranslations(): Record<string, string> {
    return {
      'IN_PROGRESS': this.translate.instant('status.IN_PROGRESS'),
      'COMPLETED': this.translate.instant('status.COMPLETED'),
      'CANCELLED': this.translate.instant('status.CANCELLED'),
      'REJECTED': this.translate.instant('status.REJECTED'),
      'NO_STARTED': this.translate.instant('status.NO_STARTED'),
      'PARTIAL_DELIVERY': this.translate.instant('status.PARTIAL_DELIVERY'),
      'true': 'Sim',
      'false': 'Não',
      'Sim': 'Sim',
      'Não': 'Não',
      '-': '-'
    };
  }

  private mapAssemblyLabels(): Record<string, string> {
    return {
      'workOrder': 'Work Order',
      'woSap': 'W.O SAP',
      'partNumber': 'Part Number',
      'quantidade': 'Quantidade',
      'dataAbertura': 'Data de Abertura',
      'smtLine': 'Linha SMT',
      'priority': 'Prioridade',
      'statusMontagem': 'Status da Montagem',
      'startTime': 'Início da Montagem',
      'elapsedTime': 'Tempo Decorrido',
      'assemblyPercentage': '% Double Checking',
      'materialReceived': 'Material Recebido',
      'materialTableDisplay': 'Status do Material'
    };
  }
}
