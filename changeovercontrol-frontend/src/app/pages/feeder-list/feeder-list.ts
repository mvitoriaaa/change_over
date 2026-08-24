import {ChangeDetectionStrategy, Component, computed, effect, inject, OnDestroy, OnInit, signal,} from '@angular/core';
import {DatePipe} from '@angular/common';
import {MatDialog} from '@angular/material/dialog';
import {AuthService} from '../../services/auth.service';
import {AppTitleComponent} from '../../components/app-tittle/app-title.component';
import {FeederFilters, FeederListHistoryItem, FeederListService} from '../../services/feeder-list-service';
import {AppTableComponent, TableColumn, TableData} from '../../components/app-table/app-table.component';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {combineLatest, Subscription} from 'rxjs';
import {debounceTime, distinctUntilChanged, map} from 'rxjs/operators';
import {SortCriteria} from '../../services/work-order-service';
import {PageEvent} from '@angular/material/paginator';
import {Status} from '../../shared/enums/status';
import {WebsocketService} from '../../shared/websocket/services/websocket.service';
import {WebsocketTopics} from '../../shared/websocket/enums/websocket-topics';
import {AppSearchbarComponent} from '../../components/app-searchbar/app-searchbar.component';
import {FormControl, FormsModule, ReactiveFormsModule} from '@angular/forms';
import {FilterPeriod, PeriodData} from "../../shared/filter/filter-period/filter-period";
import {AppBreadcrumbComponent, BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppViewDetails} from '../../components/app-view-details/app-view-details';
import {NotificationService} from '../../services/notification-service';
import {GenericDropdownComponent} from '../../shared/filter/generic-dropdown/generic-dropdown';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInput} from '@angular/material/input';
import {MatDatepickerModule, MatDatepickerToggle} from '@angular/material/datepicker';
import {MatNativeDateModule} from '@angular/material/core';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {MatTooltipModule} from '@angular/material/tooltip';
import {AppModalConfirmation} from '../../components/app-modal-confirmation/app-modal-confirmation';
import {ActionButtons} from '../../components/app-table/app-table-directives';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

@Component({
  selector: 'app-feeder-list',
  standalone: true,
  imports: [
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppTableComponent,
    AppSearchbarComponent,
    GenericDropdownComponent,
    ReactiveFormsModule,
    FormsModule,
    MatFormFieldModule,
    MatInput,
    MatDatepickerToggle,
    MatDatepickerModule,
    MatNativeDateModule,
    FilterPeriod,
    MatIconModule,
    MatButtonModule,
    MatTooltipModule,
    ActionButtons,
    TranslatePipe,
  ],
  templateUrl: './feeder-list.html',
  styleUrl: './feeder-list.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [DatePipe]
})

export class FeederList implements OnInit, OnDestroy {
  private readonly _topics: WebsocketTopics[] = [WebsocketTopics.FEEDERlIST_CREATED, WebsocketTopics.FEEDERlIST_UPDATED];

  constructor() {
    this.loadPartNumbers();
    effect(() => {
      this.params();
      this.refreshTrigger();
      this.getTableData();
    });
  }

  isLoading = computed(() => {
    return this.feederlistService.loading();
  });

  ngOnInit(): void {
    if (this.authService.isAuthenticated()) {
      this.websocketService.subscribeToTopics(...this._topics);

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.FEEDERlIST_CREATED)
          .subscribe(newFeederList => {
            this.toastService.showSuccess("Feeder List Carregado")
            this.refreshTrigger.update(count => count + 1);
            this.loadPartNumbers();
          })
      );

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.FEEDERlIST_UPDATED)
          .subscribe(updatePayload => {
            this.refreshTrigger.update(count => count + 1);
            this.loadPartNumbers();
          })
      )
    }

    this.subscriptions.add(
      this.partNumberControl.valueChanges.subscribe(values => {
        this.selectedPartNumbers.set(values);
        this.pageIndex.set(0);
      })
    );
  }

  ngOnDestroy(): void {
    this.websocketService.unsubscribeFromTopics(...this._topics);
    this.subscriptions.unsubscribe();
  }

  protected activeDate = signal(false);
  private websocketService = inject(WebsocketService);
  private toastService = inject(NotificationService);
  readonly dialog = inject(MatDialog);
  private authService = inject(AuthService);
  private feederlistService = inject(FeederListService);
  private translate = inject(TranslateService);
  private allFeederLists = signal<TableData[]>([]);
  private subscriptions = new Subscription();
  private documentClickListener: EventListener | null = null;

  readonly partNumberControl = new FormControl<string[]>([], {nonNullable: true});
  protected readonly partNumberItems = computed(() =>
    this.partNumberOptions().map(pn => ({label: pn, value: pn}))
  );
  private readonly sortPropertyMap: { [key: string]: string } = {
    dataAbertura: 'uploadedAt',
    dataFinalizacao: 'finalizedAt',
  };


  historyLoading = signal(false);
  pageSize = signal(10);
  pageIndex = signal(0);
  private refreshTrigger = signal(0);
  partNumberOptions = signal<string[]>([]);
  selectedPartNumbers = signal<string[]>([]);
  clearPartNumberButtonDisabled = signal<boolean>(true);
  totalItemsFromServer = signal(0)
  protected notFoundTxt = signal(this.translate.instant('feederList.notFound'));

  feederListData = signal<TableData | null>(null);
  private rawFeederListHistory = signal<FeederListHistoryItem[]>([]);

  sortState = signal<SortCriteria[]>([
    {property: this.sortPropertyMap['dataAbertura'], direction: 'desc'},
  ]);


  displayPartNumbers = computed(() => {
    const selected = this.selectedPartNumbers();
    if (selected.length === 0) {
      return 'Part Number';
    }
    return selected.join(', ');
  });

  private searchInput = signal('');
  searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(300), distinctUntilChanged()),
    {initialValue: ''}
  );

  breadcrumbs = signal<BreadcrumbItem[]>([
    {label: 'Feeder List'},
    {label: ''},
  ]);

  tableData = computed(() => {
    if (this.isLoading()) {
      return [];
    }
    return this.allFeederLists();
  });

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

  protected onTableAction(event: { action: string; row: TableData }): void {
    let data: TableData = {
      "partNumber": event.row['partNumber'],
      "bomRevision": event.row['bomRevision'] ? event.row['bomRevision'] : "-",
      "dataCarregamento": event.row['creationDate'].split(" ")[0],
      "status": event.row['status'],
      "grupo": event.row['group'] ? event.row['group'] : "-",
    }

    this.feederListData.set(data);
    this.rawFeederListHistory.set([]);
    this.historyLoading.set(true);

    this.feederlistService.getFeederListHistory(event.row['partNumber']).subscribe({
      next: (history) => {
        this.rawFeederListHistory.set(history);
        this.historyLoading.set(false);
        this.openViewDetails();
      },
      error: (err) => {
        console.error('Erro ao buscar histórico da WO:', err);
        this.historyLoading.set(false);
      },
    });
  }

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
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

  onSearchChange(searchValue: string): void {
    this.searchInput.set(searchValue);
    this.pageIndex.set(0);
  }

  onPartNumbersChange(value: string[]) {
    this.selectedPartNumbers.set(value);
  }

  private loadPartNumbers(): void {
    this.feederlistService.getPartNumbers().subscribe({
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

  private formatDateTimeForBackend(date: Date | null | undefined, time: string | null | undefined): string {

    if (typeof date === "undefined" || date === null) return "";


    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate())?.padStart(2, '0');
    //
    return `${year}-${month}-${day}T${time}`;
  }

  private formatDateTimeForm(dateTime: string | undefined): string | undefined {
    if (!dateTime) return undefined;

    const year = dateTime.split("T")[0].split("-")[0];
    const month = dateTime.split("T")[0].split("-")[1];
    const day = dateTime.split("T")[0].split("-")[2];

    const hours = dateTime.split("T")[1].split(":")[0];
    const minutes = dateTime.split("T")[1].split(":")[1];

    return `${day}/${month}/${year} às ${hours}h${minutes}`;
  }

  private isDatePickerClick(element: HTMLElement): boolean {
    const excludedClasses = [
      'mat-calendar',
      'mat-calendar-body',
      'mat-calendar-body-cell',
      'ngx-mat-timepicker',
      'ngx-mat-timepicker-dialog',
      'mat-datepicker',
      'mat-datepicker-content',
      'cdk-overlay-container',
      'mat-dialog-container',
    ];

    return excludedClasses.some(className => {
      return (
        element.classList?.contains(className) ||
        element.closest(`.${className}`) !== null
      );
    });
  }

  //Ação dropdown
  toggleDropdown(event: MouseEvent) {
    event.stopPropagation();

    const target = event.target as HTMLElement;
    if (target.classList.contains('clear-icon')) return;

    if (target.tagName.toLowerCase() === 'mat-label') return;

    this.activeDate.update(value => {
      if (!value) {
        this.addDocumentClickListener();
      } else {
        this.removeDocumentClickListener();
      }
      return !value;
    });
  }

  private addDocumentClickListener(): void {
    this.removeDocumentClickListener();

    const listener: EventListener = (event: Event) => {
      const clickedElement = (event.target as HTMLElement);
      const containerPeriod = document.querySelector('.container-period');

      if (containerPeriod && !containerPeriod.contains(clickedElement) &&
        !this.isDatePickerClick(clickedElement)) {
        this.activeDate.set(false);
        this.removeDocumentClickListener();
      }
    };

    this.documentClickListener = listener;
    document.addEventListener('click', listener);
  }

  private removeDocumentClickListener(): void {
    if (this.documentClickListener) {
      document.removeEventListener('click', this.documentClickListener);
      this.documentClickListener = null;
    }
  }

  selectedPeriodData = signal<PeriodData>({});

  // ativando filtragem part number
  activeFilters = computed(() => {
    const filters: FeederFilters = {};

    filters.startDate = this.formatDateTimeForBackend(
      this.selectedPeriodData().startDate,
      this.selectedPeriodData().startTime + ":00"
    );

    filters.endDate = this.formatDateTimeForBackend(
      this.selectedPeriodData().endDate,
      this.selectedPeriodData().endTime + ":59"
    );

    filters.partNumbers = this.selectedPartNumbers();

    filters.keyword = this.searchTerm();

    return filters
  })

  inputDateForm = computed(() => {
    const initial = this.formatDateTimeForm(this.activeFilters().startDate)
    const final = this.formatDateTimeForm(this.activeFilters().endDate)

    if (initial && final) {
      return initial + "  |  " + final
    }

    return ""
  })

  private params = computed(() => ({
    filters: this.activeFilters(),
    sort: this.sortState(),
    page: this.pageIndex(),
    pageSize: this.pageSize(),
  }));

  handleApplyFilters(selectedPeriod?: PeriodData): void {
    const filters: PeriodData = {};

    const inicialDate = selectedPeriod?.startDate ? selectedPeriod.startDate : new Date();
    const finalDate = selectedPeriod?.endDate ? selectedPeriod.endDate : new Date();

    const initialHours = selectedPeriod?.startTime ? selectedPeriod.startTime : "00:00";
    const finalHours = selectedPeriod?.endTime ? selectedPeriod.endTime : "23:59";

    filters.startDate = inicialDate
    filters.endDate = finalDate
    filters.startTime = initialHours
    filters.endTime = finalHours

    this.selectedPeriodData.set(filters);
    this.pageIndex.set(0);
    this.activeDate.set(false)
  }

  //Partnumbers que foram selecionados e adicionados ao activeFilter que posteriormente
  // foi para o params, sao adicionado ao serviço de get dos feederList
  private getTableData(): void {
    const currentParams = this.params();
    this.feederlistService.getFeederLists(currentParams.page, currentParams.pageSize, currentParams.filters)
      .subscribe({
        next: (result) => {
          const tableData = result.tableData.map((item: any) => ({
            ...item,
            group: item.group ?? item.bom?.groups ?? null,
          }));
          this.allFeederLists.set(tableData)
          this.totalItemsFromServer.set(result.totalItems)

          if (!this.hasActiveFilters() && this.searchInput().length === 0) {
            this.notFoundTxt.set(this.translate.instant('feederList.notFound'));
          } else {
            this.notFoundTxt.set(this.translate.instant('table.notFound.noResults'));
          }
        },
        error: (error) => {
          this.allFeederLists.set([]);
        },
        complete: () => {
          this.feederlistService.loading.set(false);
        }
      });
  }

  openViewDetails(): void {
    const data = this.feederListData();
    const dialogRef = this.dialog.open(AppViewDetails, {
      panelClass: 'large-dialog',
      data: {
        title: this.translate.instant('modals.viewDetails.titleFeederList'),
        items: data,
        history: this.rawFeederListHistory(),
        loading: this.historyLoading(),
        ignoredFields: ["feederListImport", "isCreatedByLastBom", "plateRevision", "bomUpdated", "versionFile", "userCreation"],
        historyRoute: `/change-over-control/feeder-list/history/${data?.['partNumber']}`,
        historyState: {
          grupo: data?.['grupo'] ?? '-',
          statusAtual: data?.['status'] ?? '-',
          workOrder: data?.['workOrder'] ?? '-',
        },
      },
    });
    dialogRef.afterClosed()
  }

  onClearDates() {
    if (this.hasActivePeriodFilters()) {
      this.activeDate.set(false);
      this.selectedPeriodData.set({});
      this.refreshTrigger.update(count => count + 1);
    }
  }

  protected hasActiveFilters = computed(() => {
    return (
      this.hasActivePeriodFilters() ||
      this.selectedPartNumbers().length > 0 ||
      this.searchTerm() !== ''
    );
  });

  protected hasActivePeriodFilters = computed(() => {
    const periodData = this.selectedPeriodData();
    return !!(
      periodData.startDate ||
      periodData.endDate ||
      periodData.startTime ||
      periodData.endTime
    );
  });

  currentTableColumns = toSignal(
    combineLatest([
      this.translate.stream('feederList.columns.partNumber'),
      this.translate.stream('feederList.columns.group'),
      this.translate.stream('feederList.columns.bomUpdated'),
      this.translate.stream('feederList.columns.feederListGenerated'),
      this.translate.stream('feederList.columns.status'),
      this.translate.stream('feederList.columns.actions'),
    ]).pipe(
      map(([partNumber, group, bomUpdated, feederListGenerated, status, actions]) => [
        {key: 'partNumber', label: partNumber, type: 'text'},
        {key: 'group', label: group, type: 'text'},
        {key: 'bomUpdated', label: bomUpdated, type: 'icon-check-circle'},
        {key: 'feederListGenerated', label: feederListGenerated, type: 'icon-check-circle'},
        {key: 'status', label: status, type: Status},
        {key: 'actions', label: actions, type: 'action'},
      ] as TableColumn[])
    ),
    {initialValue: [] as TableColumn[]}
  );

  handleApplyPartNumberFilters(selectedPartnumbers?: string[]): void {
    this.clearPartNumberButtonDisabled.set(false)
    if (selectedPartnumbers && selectedPartnumbers.length > 0) {
      this.selectedPartNumbers.set(selectedPartnumbers)
    }
  }

  handleClearPartNumberFilter(): void {
    this.partNumberControl.setValue([]);
  }

  canInformFeederList(row: TableData): boolean {
    return row['status'] !== Status.COMPLETED;
  }

  onInformFeederList(row: TableData): void {
    const dialogRef = this.dialog.open(AppModalConfirmation, {
      panelClass: 'confirm-dialog',
      data: {
        title: 'Deseja informar que o Feeder List foi gerado?',
        content: '',
      },
    });

    dialogRef.afterClosed().subscribe((confirmed: boolean) => {
      if (!confirmed) return;

      const partNumber = row['partNumber'];
      const group = row['group'];

      this.feederlistService.informFeederList(partNumber, group).subscribe({
        next: () => {
          this.toastService.showSuccess('Feeder List Informado com sucesso.');
          this.refreshTrigger.update(count => count + 1);
        },
        error: () => {
          this.toastService.showError('Erro ao informar Feeder List.');
        },
      });
    });
  }
}
