import {Component, computed, effect, inject, input, OnInit, output, Signal, signal, untracked} from '@angular/core';
import {AppTableComponent, TableColumn, TableData} from "../../../../components/app-table/app-table.component";
import {PageEvent} from '@angular/material/paginator';
import {SortCriteria} from '../../../../services/work-order-service';
import {
  NextOperatorChecklistFilters,
  OperatorChecklistService
} from '../../../../services/checklist/operator-checklist-service';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {debounceTime, distinctUntilChanged, map} from 'rxjs/operators';
import {combineLatest} from 'rxjs';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {Status} from '../../../../shared/enums/status';
import {SmtLine} from '../../../../components/app-filter-modal/app-filter-modal.component';
import {ActionButtons} from '../../../../components/app-table/app-table-directives';
import {MatTooltip} from '@angular/material/tooltip';
import {MatProgressSpinner} from '@angular/material/progress-spinner';
import {NotificationService} from '../../../../services/notification-service';
import {Router} from '@angular/router';
import {AuthService} from '../../../../services/auth.service';
import {DeviceService} from '../../../../services/device/device.service';


@Component({
  selector: 'app-history-tab',
  imports: [
    AppTableComponent,
    ActionButtons,
    MatTooltip,
    MatProgressSpinner,
    TranslatePipe,
  ],
  templateUrl: './history-tab.html',
  styleUrl: './history-tab.scss',
})
export class HistoryTab implements OnInit {

  dataLoaded = output<{
    partNumbers: string[],
    smtLines: SmtLine[]
  }>();



  public hasRole = false;

  private readonly authService = inject(AuthService);
  private translate = inject(TranslateService);
  public operatorChecklistService = inject(OperatorChecklistService);
  private _notification: NotificationService = inject(NotificationService);
  private readonly deviceService: DeviceService = inject(DeviceService);

  private readonly _router: Router = inject(Router);
  private allChecklists = signal<TableData[]>([]);
  private refreshTrigger = signal(0);
  loadingReportRows = signal<Set<any>>(new Set());

  pageSize = signal(10);
  pageIndex = signal(0);
  totalItemsFromServer = signal(0);
  private requestGeneration = 0;
  activeFilters = input<NextOperatorChecklistFilters>({})
  searchInput = input<string>("");

  searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(300), distinctUntilChanged()),
    {initialValue: ''}
  );
  sortState = signal<SortCriteria[]>([
    {property: 'createdAt', direction: 'desc'},
  ]);
  protected notFoundtxt: Signal<string> = signal('');
  private params = computed(() => ({
    filters: this.activeFilters(),
    page: this.pageIndex(),
    size: this.pageSize(),
    sort: this.sortState(),
    keyword: this.searchTerm()
  }));

  tableData = computed(() => {
    if (this.isLoading()) {
      return [];
    }
    return this.allChecklists();
  });
  isLoading = computed(() => {
    return this.operatorChecklistService.loading();
  });

  isDesktop = signal(this.deviceService.isDesktop());

  constructor() {

    window.addEventListener('resize', () => {
      this.isDesktop.set(this.deviceService.isDesktop());
    });


    effect(() => {
      this.activeFilters();
      this.searchTerm();
      untracked(() => this.pageIndex.set(0));
    });

    effect(() => {
      this.params();
      this.refreshTrigger();
      this.refreshTableData();
    });

    const hasActiveFilters = computed(() => {
      const filters = this.activeFilters();
      return Object.values(filters).some(value => {
        if (Array.isArray(value)) return value.length > 0;
        if (typeof value === 'object' && value !== null) return Object.values(value).some(v => v !== null && v !== '');
        return value !== null && value !== '';
      });
    });

    this.notFoundtxt = toSignal(
      combineLatest([
        toObservable(this.searchTerm),
        toObservable(hasActiveFilters),
        this.translate.stream('table.notFound.noResults'),
        this.translate.stream('table.notFound.noHistoryCheckLists')
      ]).pipe(
        map(([keyword, hasFilters, noResults, noHistory]) => {
          if ((keyword && keyword.length > 0) || hasFilters) {
            return noResults;
          }
          return noHistory;
        })
      ),
      {initialValue: ''}
    );
  }

  onPageChange(event: PageEvent) {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
  }

  refreshData(): void {
    this.refreshTrigger.update(count => count + 1);
  }

  ngOnInit() {
    // this._authService.setLoggedUser(user);
    this.loadPartNumbers();
    this.loadSmtLines();
    this.hasRole = this.authService.hasRole(
      'OPERATOR_CHECKLIST_OPERATOR'
    );

  }

  onSortChanged(sortEvent: { key: string; direction: string }) {
    this.sortState.update(currentSorts => {
      let newSorts = [...currentSorts];

      if (sortEvent.direction === 'clear') {
        newSorts = newSorts.filter(s => s.property !== sortEvent.key);
        if (newSorts.length === 0) {
          return [{property: 'createdAt', direction: 'desc'}];
        }
        return newSorts;
      }

      const existingIndex = newSorts.findIndex(s => s.property === sortEvent.key);
      if (existingIndex > -1) {
        newSorts[existingIndex].direction = sortEvent.direction;
      } else {
        newSorts.push({property: sortEvent.key, direction: sortEvent.direction});
      }

      return newSorts;
    });
  }


  private refreshTableData(): void {
    const generation = ++this.requestGeneration;
    const currentParams = this.params();
    this.operatorChecklistService.loading.set(true);
    this.allChecklists.set([]);

    this.operatorChecklistService.getHistoryOperatorChecklist(
      currentParams.page,
      currentParams.size,
      currentParams.filters,
      currentParams.sort,
      currentParams.keyword
    ).subscribe({
      next: (result) => {
        if (this.requestGeneration !== generation) return;
        this.totalItemsFromServer.set(result.totalItems);
        this.allChecklists.set(result.tableData);
        this.emitDataToParent();
      },
      error: (error) => {
        if (this.requestGeneration !== generation) return;
        console.error('Erro ao carregar histórico de checklists:', error);
        this.allChecklists.set([]);
        this.totalItemsFromServer.set(0);
      },
      complete: () => {
        if (this.requestGeneration !== generation) return;
        this.operatorChecklistService.loading.set(false);
      }
    });
  }

  partNumberOptions = signal<string[]>([]);
  smtLines = signal<SmtLine[]>([]);

  private emitDataToParent(): void {
    const partNumbers = this.partNumberOptions();
    const smtLines = this.smtLines();

    this.dataLoaded.emit({
      partNumbers,
      smtLines
    });
  }

  historyColumns = toSignal(
    combineLatest([
      this.translate.stream('table.columns.woSap'),
      this.translate.stream('table.columns.partNumber'),
      this.translate.stream('table.columns.smtLine'),
      this.translate.stream('table.columns.startTime'),
      this.translate.stream('table.columns.endTime'),
      this.translate.stream('table.columns.totalTime'),
      this.translate.stream('table.columns.status'),
      this.translate.stream('table.columns.actions'),

    ]).pipe(
      map(([woSap, partNumber, smtLine, startTime, endTime, totalTime, status, actions]) => [
        {key: 'workOderSapNumber', label: woSap, type: 'text'},
        {key: 'workOrderPartNumber', label: partNumber, type: 'text'},
        {key: 'workOrderSmtLine', label: smtLine, type: 'text'},
        {key: 'startTime', label: startTime, type: 'date-time'},
        {key: 'endTime', label: endTime, type: 'date-time'},
        {key: 'totalTime', label: totalTime, type: 'time'},
        {key: 'checkListStatus', label: status, type: Status},
        {key: 'actions', label: actions, type: 'action'},
      ] as TableColumn[])
    ),
    {initialValue: [] as TableColumn[]}
  );

  onViewClick(row: TableData): void {
    if (!row?.['id']) {
      console.warn('ID da linha inválido');
      return;
    }
    this._router.navigate(['/change-over-control', 'checklist', 'visualizacao', row['id']]);
  }

  onClick(row: any) {
    if (!row?.id) {
      console.warn('ID da linha inválido');
      return;
    }

    this.setRowLoading(row.id, true);

    this.operatorChecklistService.generateOperatorChecklistReport(row.id).subscribe({
      next: (data: Blob) => {
        this.setRowLoading(row.id, false);

        if (data.size === 0) {
          this._notification.showError(this.translate.instant('messages.error.checklistReportError'));
          console.error('Falha ao gerar PDF: blob vazio retornado pelo servidor');
          return;
        }

        const url = window.URL.createObjectURL(data);
        const windowFeatures = "width=1080,height=720,resizable=yes,scrollbars=yes,status=yes";
        const pdfWindow = window.open(url, '_blank', windowFeatures);

        if (pdfWindow) {
          pdfWindow.focus();

          const checkWindow = setInterval(() => {
            if (pdfWindow.closed) {
              window.URL.revokeObjectURL(url);
              clearInterval(checkWindow);
            }
          }, 1000);
        } else {
          this._notification.showInfo(this.translate.instant('messages.info.permitPopupAlert'));
        }
      },
      error: (err) => {
        this.setRowLoading(row.id, false);
        this._notification.showError(this.translate.instant('messages.error.checklistReportError'));
        console.error('Falha ao gerar PDF:', err);
      }
    });
  }

  private setRowLoading(id: any, loading: boolean): void {
    this.loadingReportRows.update(set => {
      const next = new Set(set);
      if (loading) next.add(id);
      else next.delete(id);
      return next;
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


}
