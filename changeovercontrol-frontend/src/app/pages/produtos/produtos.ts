import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  OnDestroy,
  OnInit,
  Signal,
  signal,
  WritableSignal
} from '@angular/core';
import {CommonModule, DatePipe} from '@angular/common';
import {BehaviorSubject, combineLatest, merge, Subscription, tap} from 'rxjs';
import {debounceTime, distinctUntilChanged, map} from 'rxjs/operators';
import {PageEvent} from '@angular/material/paginator';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {MatDialog} from '@angular/material/dialog';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';

import {AppSearchbarComponent} from '../../components/app-searchbar/app-searchbar.component';
import {AppTitleComponent} from '../../components/app-tittle/app-title.component';
import {AppTableComponent, TableColumn, TableData} from '../../components/app-table/app-table.component';
import {MatDividerModule} from '@angular/material/divider';
import {AppViewDetails} from '../../components/app-view-details/app-view-details';
import {WebsocketService} from '../../shared/websocket/services/websocket.service';
import {BomFilters, BomItemHistoryItem, BomSortCriteria, IBom} from '../../models/BillOfMaterials';
import {AuthService} from '../../services/auth.service';
import {FilterPeriod, PeriodData} from '../../shared/filter/filter-period/filter-period';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatDatepickerModule, MatDatepickerToggle} from '@angular/material/datepicker';
import {MatNativeDateModule} from '@angular/material/core';
import {MatIconModule} from '@angular/material/icon';
import {AppBreadcrumbComponent, BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {NotificationService} from '../../services/notification-service';
import {WebsocketTopics} from '../../shared/websocket/enums/websocket-topics';
import {websocketBodyBomCreated, websocketBodyBomUpdated} from '../../shared/websocket/interfaces/websocket-messages';
import {BomService} from '../../services/bom-service';
import {CustomCell} from '../../components/app-table/app-table-directives';
import {HttpErrorResponse, HttpStatusCode} from '@angular/common/http';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {LangService} from '../../services/lang-service';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {AppCadastroBom} from '../../components/app-cadastro-bom/app-cadastro-bom';


@Component({
  selector: 'app-produtos',
  standalone: true,
  imports: [
    CommonModule, AppTitleComponent, AppSearchbarComponent,
    AppTableComponent, MatDividerModule, AppBreadcrumbComponent, MatProgressSpinnerModule,
    FilterPeriod, MatFormFieldModule, FormsModule, ReactiveFormsModule, MatInputModule,
    MatDatepickerToggle, MatDatepickerModule, MatNativeDateModule, MatIconModule, CustomCell, TranslatePipe, AppButtonComponent
  ],
  templateUrl: './produtos.html',
  styleUrl: './produtos.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [DatePipe]
})
export class ProdutosComponent implements OnInit, OnDestroy {

  readonly dialog = inject(MatDialog);
  private readonly _topics: WebsocketTopics[] = [WebsocketTopics.BOM_CREATED, WebsocketTopics.BOM_UPDATED];
  private readonly _notificationService: NotificationService = inject(NotificationService);
  private readonly _datePipe: DatePipe = inject(DatePipe);
  private translate = inject(TranslateService);
  private langService = inject(LangService);


  public bomService = inject(BomService);
  private websocketService = inject(WebsocketService);
  private authService = inject(AuthService);

  private subscriptions = new Subscription();
  private searchSubject: BehaviorSubject<string> = new BehaviorSubject("");

  protected textNotFound: Signal<string> = signal('');


  activeTab = signal<'atuais' | 'historico'>('atuais');
  historyLoading = signal(false);
  pageSize = signal(10);
  pageIndex = signal(0);
  public totalItemsFromServer: WritableSignal<number> = signal(0);
  activeDate = signal(false);
  selectedPeriodData = signal<PeriodData>({});
  bomData = signal<TableData | null>(null);
  private rawBomHistory = signal<BomItemHistoryItem[]>([]);
  private documentClickListener: EventListener | null = null;

  breadcrumbs = computed<BreadcrumbItem[]>(() => [
    {label:this.translate.instant('titles.products')},
    {label: this.translate.instant('titles.billOfMaterials')}
  ]);


  // ativando filtragem part number
  activeFilters = computed(() => {
    const filters: BomFilters = {};

    filters.startDate = this.formatDateTimeForBackend(
      this.selectedPeriodData().startDate,
      this.selectedPeriodData().startTime + ":00"
    );

    filters.endDate = this.formatDateTimeForBackend(
      this.selectedPeriodData().endDate,
      this.selectedPeriodData().endTime + ":59"
    );

    filters.keyword = this.searchInput();
    return filters
  })

  protected hasActivePeriodFilters = computed(() => {
    const periodData = this.selectedPeriodData();
    return !!(
      periodData.startDate ||
      periodData.endDate ||
      periodData.startTime ||
      periodData.endTime
    );
  });

  onClearDates() {
    if (this.hasActivePeriodFilters()) {
      this.activeDate.set(false);
      this.selectedPeriodData.set({});
      this.handleApplyFilters(undefined, true);
    }
  }

  private formatDateTimeForm(dateTime: string | undefined): string | undefined {
    if (!dateTime) return undefined;

    const datePart = this._datePipe.transform(
      dateTime,
      this.langService.dateFormat(),
      undefined,
      this.langService.locale()
    );
    const hourPart = this._datePipe.transform(dateTime, 'HH', undefined, this.langService.locale());
    const minutePart = this._datePipe.transform(dateTime, 'mm', undefined, this.langService.locale());

    if (!datePart || !hourPart || !minutePart) {
      return undefined;
    }

    return `${datePart} ${this.translate.instant('modals.history.at')} ${hourPart}h${minutePart}`;
  }

  inputDateForm = computed(() => {
    const initial = this.formatDateTimeForm(this.activeFilters().startDate)
    const final = this.formatDateTimeForm(this.activeFilters().endDate)

    if (initial && final) {
      return initial + "  |  " + final
    }

    return ""
  })

  hasActiveFilters = computed(() => {
    const filters = this.activeFilters();
    return Object.values(filters).some(value => {
      if (Array.isArray(value)) {
        return value.length > 0;
      }

      if (value instanceof Date) {
        return true;
      }

      if (typeof value === 'string') {
        return value.trim().length > 0;
      }

      return value !== null && value !== undefined;
    });
  });


  private readonly sortPropertyMap: { [key: string]: string } = {
    dataCarregamento: 'uploadedAt',
  };

  sortState = signal<BomSortCriteria[]>([
    {property: 'uploadedAt', direction: 'desc'},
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

  private searchInput = signal('');
  searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(300), distinctUntilChanged()),
    {initialValue: ''}
  );

  public allBomData = signal<TableData[]>([]);

  private params = computed(() => ({
    filters: this.activeFilters(),
    sort: this.sortState(),
  }));

  constructor() {
    this.searchSubject.pipe(debounceTime(700)).subscribe({
      next: (value: string) => {
        this.searchInput.set(value);
        this.handleApplyFilters();
      }
    });
    this.textNotFound = toSignal(
      combineLatest([
        toObservable(this.activeTab),
        toObservable(this.searchTerm),
        toObservable(this.hasActiveFilters),
        this.translate.stream('table.notFound.noResults'),
        this.translate.stream('table.notFound.noResults'),
        this.translate.stream('table.notFound.noResults')
      ]).pipe(
        map(([, , , noResults]) => noResults)
      ),
      { initialValue: '' }
    );
  }

  protected readonly isLoading = this.bomService.loading;

  private updateTableData(bom: websocketBodyBomCreated | websocketBodyBomUpdated): void {
    const aux: TableData[] = [...this.allBomData()];
    const tdBom: TableData = this.bomService.modelToTabeData(bom as IBom);

    if (bom.isUpdate) {
      const index: number = this.allBomData().findIndex(value =>
        value["partNumber"] === bom.partNumber &&
        value["bomRevision"] !== bom.bomRevision
      );

      if (index !== -1) {
        aux.splice(index, 1);
        aux.unshift(tdBom);
        this.allBomData.set(aux);
      }
      return;
    }

    aux.unshift(tdBom)
    if (aux.length > this.pageSize()) aux.pop();
    this.allBomData.set(aux);
    this._notificationService.showSuccess(this.translate.instant('cadastroBom.successCreate'));
    this.totalItemsFromServer.set(this.totalItemsFromServer() + 1);
  }

  private handleWebsocketMessages(): void {
    const obsCreate$ = this.websocketService.getTopicObservable(WebsocketTopics.BOM_CREATED);
    const obsUpdate$ = this.websocketService.getTopicObservable(WebsocketTopics.BOM_UPDATED);

    merge(
      obsCreate$.pipe(tap(value => value.isUpdate = false)),
      obsUpdate$.pipe(tap(value => value.isUpdate = true))
    ).subscribe({
      next: (bom: websocketBodyBomCreated | websocketBodyBomUpdated) => {
        this.updateTableData(bom);
      }
    })
  }

  ngOnInit(): void {
    this.isLoading.set(true);
    if (this.authService.isAuthenticated()) {
      this.websocketService.subscribeToTopics(...this._topics);
      this.handleWebsocketMessages();
    }
  }

  ngOnDestroy(): void {
    this.websocketService.unsubscribeFromTopics(...this._topics);
    this.subscriptions.unsubscribe();
  }

  onSortChanged(sortEvent: { key: string; direction: string }): void {
    if (sortEvent.key !== 'dataCarregamento') return;
    const property = this.sortPropertyMap[sortEvent.key];
    this.sortState.set([{property, direction: sortEvent.direction}]);
    this.pageIndex.set(0);
    this.refreshTableData();
  }

  private refreshTableData(): void {
    this.isLoading.set(true);
    const currentParams = this.params();
    this.bomService.getBoms(this.pageIndex(), this.pageSize(), currentParams.filters, 'historico', currentParams.sort).subscribe({
      next: result => {
        this.allBomData.set(result.tableData);
        this.totalItemsFromServer.set(result.totalElements);
      },
      error: (error: HttpErrorResponse) => {
        if (error.status !== HttpStatusCode.Unauthorized) {
          let err: string = error.error?error.error.message:"";
          if (err === "end date cannot be later than today's date") err = "A data final não pode ser maior que hoje!";
          this._notificationService.showError(err);
        }
      },
      complete: () => {
        this.isLoading.set(false);
      }
    });
    this.activeDate.set(false);
  }

  private formatDateTimeForBackend(date: Date | null | undefined, time: string | null | undefined): string {

    if (typeof date === "undefined" || date === null) return "";


    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate())?.padStart(2, '0');
    //
    return `${year}-${month}-${day}T${time}`;
  }

  onSearchChange(searchValue: string): void {
    this.searchSubject.next(searchValue);
  }

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.refreshTableData();
  }

  handleApplyFilters(selectedPeriod?: PeriodData, resetIndex: boolean = true): void {
    const filters: PeriodData = {};

    if (selectedPeriod) {
      const inicialDate = selectedPeriod?.startDate ? selectedPeriod.startDate : new Date();
      const finalDate = selectedPeriod?.endDate ? selectedPeriod.endDate : new Date();

      const initialHours = selectedPeriod?.startTime ? selectedPeriod.startTime : "00:00";
      const finalHours = selectedPeriod?.endTime ? selectedPeriod.endTime : "23:59";

      filters.startDate = inicialDate
      filters.endDate = finalDate
      filters.startTime = initialHours
      filters.endTime = finalHours
      this.selectedPeriodData.set(filters);
    }

    if (resetIndex) {
      this.pageIndex.set(0);
    }
    this.refreshTableData();
  }

  toggleDropdown(event: MouseEvent): void {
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

  private removeDocumentClickListener(): void {
    if (this.documentClickListener) {
      document.removeEventListener('click', this.documentClickListener);
      this.documentClickListener = null;
    }
  }

  protected onTableAction(event: { action: string; row: TableData }): void {
    const date = this.getFormatedDate(event.row['dataCarregamento']);
    let data: TableData = {
      "partNumber": event.row['partNumber'],
      "dataEHoraCarregamento": date,
      "grupo": event.row['grupo'],
      "versaoCarregada": event.row['versao'].split(" ").slice(-1)[0]
    }

    if (event.action === 'view' || event.action === 'history') {
      this.bomData.set(data);
      this.rawBomHistory.set([]);
      this.historyLoading.set(true);

      const bomId = event.row['id'] as number;

      this.bomService.getBomHistory(bomId).subscribe({
        next: (history) => {
          this.rawBomHistory.set(history);
          this.historyLoading.set(false);
          this.openViewDetails();
        },
        error: (err) => {
          console.error('Erro ao buscar histórico do BOM:', err);
          this.historyLoading.set(false);
          this._notificationService.showError(`Erro ao buscar histórico. Detalhes: ${err.message || 'Erro desconhecido'}`);
        },
      });
    } else if (event.action === 'download' || event.action === 'file') {
      this.bomService.downloadBomFile(event.row['id'] as number).subscribe({
        next: (blob) => {
          const url = window.URL.createObjectURL(blob);
          const link = document.createElement('a');
          link.href = url;
          link.download = `${event.row['fileName']}`;
          link.click();
          window.URL.revokeObjectURL(url);
          this._notificationService.showSuccess('Arquivo baixado com sucesso');
        },
        error: (err) => {
          console.error('Erro ao baixar arquivo BOM:', err);
          this._notificationService.showError('Erro ao baixar arquivo BOM');
        },
      });
    }
  }

  openViewDetails(): void {
    const dialogRef = this.dialog.open(AppViewDetails, {
      panelClass: 'large-dialog',
      data: {
        title: this.translate.instant('modals.viewDetails.titleBOM'),
        items: this.bomData(),
        history: this.rawBomHistory(),
        loading: this.historyLoading(),
        ignoredFields: ["id", "fileName", "fileExtension", "externalIdBom",
          "createdBy", "lastModifiedBy", "lastModifiedAt", "status", "actions",
          "bomRevision", "boardRevision"]
      },
    });
    dialogRef.afterClosed().subscribe(result => {
    });
  }

  openCadastroBomDialog(): void {
    this.dialog.open(AppCadastroBom, {
      panelClass: 'filter-modal-container',
      hasBackdrop: true,
      disableClose: true,
      data: {
        onSuccess: () => {
          this.refreshTableData();
        },
      },
    });
  }

  public getFormatedDate(date: Date | string): string {
    const datePart = this._datePipe.transform(
      date,
      this.langService.dateFormat(),
      undefined,
      this.langService.locale()
    );
    const hourPart = this._datePipe.transform(date, 'HH', undefined, this.langService.locale());

    if (!datePart || !hourPart) {
      return '-';
    }

    return `${datePart} ${this.translate.instant('modals.history.at')} ${hourPart}h`;
  }

  tableColumns = toSignal(
    combineLatest([
      this.translate.stream('table.columns.partNumber'),
      this.translate.stream('table.columns.group'),
      this.translate.stream('table.columns.loadingDateTime'),
      this.translate.stream('table.columns.actions')
    ]).pipe(
      map(([partNumber, group, loadingDateTime, actions]) => [
        {key: 'partNumber', label: partNumber, type: 'text', sortable: false},
        {key: 'grupo', label: group, type: 'text', sortable: false},
        {key: 'dataCarregamento', label: loadingDateTime, type: 'date', sortable: true},
        {key: 'actions', label: actions, type: 'action'},
      ] as TableColumn[])
    ),
    {initialValue: [] as TableColumn[]}
  );

}
