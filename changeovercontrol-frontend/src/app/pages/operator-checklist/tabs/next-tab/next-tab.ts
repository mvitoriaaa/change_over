import {Component, computed, effect, inject, input, OnDestroy, OnInit, output, signal, untracked} from '@angular/core';
import {AppTableComponent, TableColumn, TableData} from '../../../../components/app-table/app-table.component';
import {PageEvent} from '@angular/material/paginator';
import {
  NextOperatorChecklistFilters,
  OperatorChecklistService,
  StartChecklistOperationResponse
} from '../../../../services/checklist/operator-checklist-service';
import {ActionButtons} from '../../../../components/app-table/app-table-directives';
import {MatIcon} from '@angular/material/icon';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {catchError, debounceTime, distinctUntilChanged} from 'rxjs/operators';
import {SmtLine} from '../../../../components/app-filter-modal/app-filter-modal.component';
import {NotificationService} from '../../../../services/notification-service';
import {MatDialog} from '@angular/material/dialog';
import {Router} from '@angular/router';
import {WebsocketService} from '../../../../shared/websocket/services/websocket.service';
import {forkJoin, Observable, of, Subscription} from 'rxjs';
import {WebsocketTopics} from '../../../../shared/websocket/enums/websocket-topics';
import {
  websocketBodyAssemblyEvent,
  websocketBodyBomCreated,
  websocketBodyBomUpdated,
  websocketBodyFeederListCreated,
  websocketBodyTrItem,
  websocketBodyWfCreated,
  websocketBodyWorkOrderPriorityUpdated
} from '../../../../shared/websocket/interfaces/websocket-messages';
import {SortCriteria} from '../../../../services/work-order-service';
import {ChecklistCardData, ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {HttpStatusCode} from '@angular/common/http';
import {TranslateService} from '@ngx-translate/core';
import {ChecklistService} from '../../../../services/checklist/checklist-service';
import {Status} from '../../../../shared/enums/status';
import {
  AppModalStartChangeover,
  StartChecklistOption,
  StartFlowOption
} from '../../../../components/app-modal-start-changeover/app-modal-start-changeover';

@Component({
  selector: 'app-next-tab',
  imports: [
    AppTableComponent,
    ActionButtons,
    MatIcon,
  ],
  templateUrl: './next-tab.html',
  styleUrl: './next-tab.scss',
})
export class NextTab implements OnInit, OnDestroy {
  private readonly _router: Router = inject(Router);
  private readonly _websocket: WebsocketService = inject(WebsocketService);
  private _subscriptions: Subscription = new Subscription();
  private readonly sortPropertyMap: { [key: string]: string } = {workOrderPriority: 'woPriority'};

  // Tópicos WebSocket que esta página deve escutar
  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.CHECKLIST_CREATED,
    WebsocketTopics.CHECKLIST_OPERATION_STARTED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED,

    WebsocketTopics.WO_CREATED,
    WebsocketTopics.WO_PRIORITY_UPDATED,
    WebsocketTopics.WO_STATUS_UPDATED,

    WebsocketTopics.BOM_CREATED,

    WebsocketTopics.FEEDERlIST_CREATED,

    WebsocketTopics.WF_CREATED,

    WebsocketTopics.TR_ITEM_CREATED,
    WebsocketTopics.TR_ITEM_STARTED,

    WebsocketTopics.ASSEMBLY_MATERIAL_UPDATED,
    WebsocketTopics.ASSEMBLY_STARTED,
    WebsocketTopics.ASSEMBLY_FINISHED
  ];

  constructor() {
    effect(() => {
      this.activeFilters();
      this.searchTerm();
      untracked(() => this.pageIndex.set(0));
    });

    effect(() => {
      this.params();
      this.getTableData();
    });

    this.translate.onLangChange.subscribe(() => {
      this.tableColumns.set(this.buildColumns());
    });
  }

  private buildColumns(): TableColumn[] {
    return [
      {key: 'workOrderPriority', label: this.translate.instant('nextTab.columns.priority'), type: 'no-edited', sortable: true},
      {key: 'workOderSapNumber', label: this.translate.instant('table.columns.woSap'), type: 'text'},
      {key: 'workOrderPartNumber', label: this.translate.instant('nextTab.columns.partNumber'), type: 'text'},
      {key: 'workOrderSmtLine', label: this.translate.instant('nextTab.columns.smtLine'), type: 'text'},
      {key: 'currentLocation', label: this.translate.instant('nextTab.columns.status'), type: Status},
      {key: 'actions', label: this.translate.instant('nextTab.columns.startChecklist'), type: 'action'},
    ];
  }

  busySmtLines = signal<string[]>([]);

  ngOnInit() {
    this.checkForRunningChecklists()
    this.loadPartNumbers();
    this.loadSmtLines();
    this.setupWebsocketSubscriptions();
  }

  ngOnDestroy() {
    this._websocket.unsubscribeFromTopics(...this._topics);
    this._subscriptions.unsubscribe();
  }

  private setupWebsocketSubscriptions(): void {
    this._websocket.subscribeToTopics(...this._topics);

    // --- BOM ---
    this.createSubscription<websocketBodyBomCreated>(
      WebsocketTopics.BOM_CREATED,
      this.translate.instant('cadastroBom.successInformed'),
      this.translate.instant('cadastroBom.errorCreateBom'),
      data => this.updateLocalList(
        item => item['workOrderPartNumber'] === data.partNumber,
        {currentLocation: 'BOM Carregada'}
      )
    );

    this.createSubscription<websocketBodyBomUpdated>(
      WebsocketTopics.BOM_UPDATED,
      this.translate.instant('cadastroBom.successInformed'),
      this.translate.instant('cadastroBom.errorCreateBom'),
      data => this.updateLocalList(
        item => item['workOrderPartNumber'] === data.partNumber,
        {currentLocation: 'BOM Carregada'}
      )
    );

    // --- Feeder List ---
    this.createSubscription<websocketBodyFeederListCreated>(
      WebsocketTopics.FEEDERlIST_CREATED,
      'Feeder List Carregado',
      'Erro ao criar Feeder List',
      (data) => this.updateLocalList(
        item => item['workOrderPartNumber'] === data.partNumber,
        {currentLocation: 'Feeder List Gerado'}
      )
    );

    // --- WF ---
    this.createSubscription<websocketBodyWfCreated>(
      WebsocketTopics.WF_CREATED,
      'WF Gerada',
      'Erro ao criar WF',
      (data) => this.updateLocalList(
        item => item['workOderSapNumber'] === data.woSapNumber,
        {currentLocation: 'WF Gerada'}
      )
    );

    // --- TtItem (Separação) ---
    this.createSubscription<websocketBodyTrItem>(
      WebsocketTopics.TR_ITEM_CREATED,
      'Separação Iniciada',
      'Erro ao iniciar separação',
      (data) => this.updateLocalList(
        item => item['workOderSapNumber'] === data.trItem.workOrder.woSapNumber,
        {currentLocation: 'Tr Gerado'}
      )
    );

    this.createSubscription<websocketBodyTrItem>(
      WebsocketTopics.TR_ITEM_STARTED,
      'Separação Iniciada',
      'Erro ao iniciar separação',
      (data) => this.updateLocalList(
        item => item['workOderSapNumber'] === data.trItem.workOrder.woSapNumber,
        {currentLocation: 'Em Separação'}
      )
    );

    // --- Assembly (Montagem) ---
    this.createSubscription<websocketBodyAssemblyEvent>(
      WebsocketTopics.ASSEMBLY_MATERIAL_UPDATED,
      'Separação Finalizada',
      'Erro no recebimento de material',
      (data) => this.updateLocalList(
        item => item['workOrderId'] === data.workOrder.id,
        {currentLocation: 'Separação Finalizada'}
      )
    );

    this.createSubscription<websocketBodyAssemblyEvent>(
      WebsocketTopics.ASSEMBLY_STARTED,
      'Montagem iniciada com sucesso!',
      'Erro ao iniciar montagem',
      (data) => this.updateLocalList(
        item => item['workOrderId'] === data.workOrder.id,
        {currentLocation: 'Montagem Iniciada'}
      )
    );

    this.createSubscription<websocketBodyAssemblyEvent>(
      WebsocketTopics.ASSEMBLY_FINISHED,
      'Montagem finalizada com sucesso!',
      'Erro ao finalizar montagem',
      (data) => this.getTableData()
    );

    // --- Wo ---
    this.createSubscription<websocketBodyWorkOrderPriorityUpdated>(
      WebsocketTopics.WO_CREATED,
      'Prioridade atualizada com sucesso.',
      'Erro ao atualizar prioridade',
      (data) => this.getTableData()
    );

    this.createSubscription<websocketBodyWorkOrderPriorityUpdated>(
      WebsocketTopics.WO_PRIORITY_UPDATED,
      'Prioridade atualizada com sucesso.',
      'Erro ao atualizar prioridade',
      (data) => this.getTableData()
    );

    this.createSubscription<any>(
      WebsocketTopics.CHECKLIST_OPERATION_STARTED,
      '',
      'Erro ao sincronizar checklist iniciado',
      (data) => {
        this.checkForRunningChecklists();
        this.getTableData();
      }
    );

  }

  private createSubscription<T>(
    topic: WebsocketTopics,
    successMsg: string,
    errorMsg: string,
    action: (data: T) => void
  ): void {
    this._subscriptions.add(
      (this._websocket.getTopicObservable(topic as any) as Observable<T>)
        .subscribe({
          next: (data: T) => {
            action(data);
            // if (successMsg) this.toastService.showSuccess(successMsg);
          },
          error: (error: any) => console.error(`${errorMsg}:`, error)
        })
    );
  }

  private updateLocalList(
    predicate: (item: TableData) => boolean,
    changes: Partial<TableData>
  ): void {
    this.operatorChecklists.update(currentList => {
      if (!currentList.some(predicate)) {
        this.getTableData()
      }

      return currentList.map(item => {
        if (predicate(item)) {
          return {...item, ...changes};
        }
        return item;
      });
    });
  }

  private loadPartNumbers(): void {
    this.operatorChecklistService.getPartNumbers().subscribe({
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
    this.operatorChecklistService.getSmtLines().subscribe({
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

  partNumberOptions = signal<string[]>([]);
  smtLines = signal<SmtLine[]>([]);
  sortState = signal<SortCriteria[]>([]);
  searchInput = input<string>("")
  searchTerm = toSignal(
    toObservable(this.searchInput).pipe(
      debounceTime(300),
      distinctUntilChanged()),
    {initialValue: ''},
  );

  dataLoaded = output<{
    partNumbers: string[],
    smtLines: SmtLine[]
  }>();

  private translate = inject(TranslateService);

  tableColumns = signal<TableColumn[]>(this.buildColumns());

  private operatorChecklistService = inject(OperatorChecklistService);
  private executionService = inject(ChecklistExecutionService);
  private checklistService = inject(ChecklistService);
  private toastService = inject(NotificationService);
  readonly dialog = inject(MatDialog);

  protected notFoundTxt = signal("")
  private operatorChecklists = signal<TableData[]>([]);
  totalItemsFromServer = signal(0);
  pageSize = signal(10);
  pageIndex = signal(0);
  private requestGeneration = 0;

  activeFilters = input<NextOperatorChecklistFilters>({})

  private params = computed(() => ({
    filters: this.activeFilters(),
    page: this.pageIndex(),
    pageSize: this.pageSize(),
    keyword: this.searchTerm(),
    sort: this.sortState()
  }));

  isLoading = computed(() => {
    return this.operatorChecklistService.loading();
  });

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
  }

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

  tableData = computed(() => {
    if (this.isLoading()) {
      return [];
    }
    return this.operatorChecklists();
  });

  private getTableData(): void {
    const generation = ++this.requestGeneration;
    const currentParams = this.params();

    this.operatorChecklists.set([])

    this.operatorChecklistService.getNextOperatorChecklist(
      currentParams.page,
      currentParams.pageSize,
      { ...currentParams.filters, statuses: ['NO_STARTED'] },
      currentParams.sort,
      currentParams.keyword
    )
      .subscribe({
        next: (result) => {
          if (this.requestGeneration !== generation) return;
          this.operatorChecklists.set(result.tableData)
          this.totalItemsFromServer.set(result.totalItems)

          if (!this.hasActiveFilters()) {
            this.notFoundTxt.set("Sem Check List em andamento.");
          } else {
            this.notFoundTxt.set("Sem resultados encontrados.");
          }
          this.emitDataToParent();
        },
        error: () => {
          if (this.requestGeneration !== generation) return;
          this.operatorChecklists.set([]);
        },
        complete: () => {
          if (this.requestGeneration !== generation) return;
          this.operatorChecklistService.loading.set(false);
        }
      });
  }

  private hasActiveFilters = computed(() => {
    const filters = this.activeFilters();
    const searchTerm = this.searchTerm();

    if (searchTerm && searchTerm.trim() !== '') {
      return true;
    }

    if (filters) {
      return !!(
        (filters.partNumbers && filters.partNumbers.length > 0) ||
        (filters.smtLines && filters.smtLines.length > 0) ||
        (filters.statuses && filters.statuses.length > 0) ||
        (filters.startDate && filters.startDate.trim() !== '') ||
        (filters.endDate && filters.endDate.trim() !== '')
      );
    }

    return false;
  });

  private emitDataToParent(): void {
    const partNumbers = this.partNumberOptions();
    const smtLines = this.smtLines();

    this.dataLoaded.emit({
      partNumbers,
      smtLines
    });
  }

  private checkForRunningChecklists(): void {
    this.executionService.getChecklistsInProgress().subscribe({
      next: (runningChecklists: ChecklistCardData[]) => {
        if (runningChecklists && runningChecklists.length > 0) {
          const smtOcupadas = runningChecklists.map(checklist => checklist.lineName);
          this.busySmtLines.set(smtOcupadas);

        } else {
          this.busySmtLines.set([]);
        }
      },
      error: (error) => {
        console.error('Erro ao verificar checklists em execução:', error);
        this.busySmtLines.set([]);
      }
    });


  }

  handleStartAction(row: any) {
    forkJoin({
      checklists: this.checklistService
        .getApprovedChecklists()
        .pipe(
          catchError((error) => {
            console.error('Erro ao carregar checklists para iniciar:', error);
            return of([]);
          })
        ),
      flows: this.checklistService
        .getAllApprovals(true, 'AUTO_SCALE', true)
        .pipe(
          catchError((error) => {
            console.error('Erro ao carregar flows para iniciar:', error);
            return of([]);
          })
        )
    }).subscribe({
      next: ({checklists, flows}) => {

        const checklistOptions: StartChecklistOption[] = checklists.map(item => ({
          id: item.id,
          label: `${item.templateName}`
        }));

        const flowOptions: StartFlowOption[] = flows
          .map(item => ({
            id: item.id ?? 0,
            title: item.title ?? ''
          }))
          .filter(item => item.id > 0 && item.title.trim() !== '');




        const dialogRef = this.dialog.open(AppModalStartChangeover, {
          panelClass: 'filter-modal-container',
          hasBackdrop: true,
          disableClose: true,
          data: {
            checklists: checklistOptions,
            flows: flowOptions
          }
        });

        dialogRef.afterClosed().subscribe(result => {
          if (!result) {
            return;
          }

          this.operatorChecklistService
            .startNextOperatorChecklist(row.workOrderId, result.checklistId, result.flowId, result.type)
            .subscribe({
              next: (response: StartChecklistOperationResponse) => {
                this._router.navigate([
                  '/change-over-control',
                  'checklist',
                  'execucao',
                  response.checklistOperationId
                ]);
                this.checkForRunningChecklists();
                this.getTableData();
              },
              error: (error) => {
                if (error.status === HttpStatusCode.NotFound) {
                  this.toastService.showInfo('Template de checklist não cadastrado.');
                  return;
                }

                if (error.status === HttpStatusCode.BadRequest) {
                  const message: string = error.error.message ?? '';
                  if (message !== '' && message.includes('cannot be disabled')) {
                    this.toastService.showInfo('Template de checklist desabilitado.');
                    return;
                  }
                }

                this.toastService.showError('Não foi possível iniciar a execução do Change Over.');
              }
            });
        });
      }
    });
  }

  protected readonly console = console;
}
