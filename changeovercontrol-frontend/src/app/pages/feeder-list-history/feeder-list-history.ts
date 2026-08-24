import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  inject,
  OnDestroy,
  OnInit,
  signal
} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';
import {combineLatest, finalize, map} from 'rxjs';
import {debounceTime, distinctUntilChanged} from 'rxjs/operators';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {takeUntilDestroyed, toObservable, toSignal} from '@angular/core/rxjs-interop';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInput} from '@angular/material/input';
import {MatDatepickerToggle} from '@angular/material/datepicker';
import {MatIconModule} from '@angular/material/icon';
import {AppPageHeaderComponent} from '../../shared/components/app-page-header/app-page-header.component';
import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {AppTableComponent, TableColumn, TableData} from '../../components/app-table/app-table.component';
import {BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {FilterPeriod, PeriodData} from '../../shared/filter/filter-period/filter-period';
import {FeederListHistoryItem, FeederListService} from '../../services/feeder-list-service';
import {NotificationService} from '../../services/notification-service';
import {
  AppHistoryInfoCardComponent,
  HistoryInfoItem
} from '../../components/app-history-info-card/app-history-info-card';
import {StatusFormatPipe} from '../../shared/pipes/status-format-pipe';
import {FeederListMessageTranslatorService} from '../../services/feeder-list-message-translator.service';

interface NavigationState {
  grupo?: string;
  statusAtual?: string;
  workOrder?: string;
}

@Component({
  selector: 'app-feeder-list-history',
  standalone: true,
  imports: [
    AppPageHeaderComponent,
    AppButtonComponent,
    AppTableComponent,
    AppHistoryInfoCardComponent,
    FilterPeriod,
    TranslatePipe,
    MatFormFieldModule,
    MatInput,
    MatDatepickerToggle,
    MatIconModule,
  ],
  templateUrl: './feeder-list-history.html',
  styleUrl: './feeder-list-history.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [StatusFormatPipe],
})
export class FeederListHistory implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly feederListService = inject(FeederListService);
  private readonly toastService = inject(NotificationService);
  private readonly translate = inject(TranslateService);
  private readonly statusFormatPipe = inject(StatusFormatPipe);
  private readonly destroyRef = inject(DestroyRef);
  private readonly messageTranslator = inject(FeederListMessageTranslatorService);


  private readonly translationChange = toSignal(this.translate.onLangChange, {initialValue: null});


  private readonly navState: Required<NavigationState> = {
    grupo:       (history.state as NavigationState)?.grupo       ?? '-',
    statusAtual: (history.state as NavigationState)?.statusAtual ?? '-',
    workOrder:   (history.state as NavigationState)?.workOrder   ?? '-',
  };

  private documentClickListener: EventListener | null = null;

  readonly partNumber = signal(this.route.snapshot.paramMap.get('partNumber') ?? '');

  readonly isLoading = signal(false);
  readonly pageSize = signal(10);
  readonly pageIndex = signal(0);
  readonly totalElements = signal(0);
  readonly activeDate = signal(false);
  readonly selectedPeriodData = signal<PeriodData>({});

  private sortColumnKey = signal('revisionDate');
  private sortDirection = signal<'asc' | 'desc'>('desc');
  private searchInput = signal('');
  private allHistoryItems = signal<FeederListHistoryItem[]>([]);

  readonly searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(300), distinctUntilChanged()),
    {initialValue: ''}
  );

  readonly breadcrumbs = signal<BreadcrumbItem[]>([
    {label: 'Feeder List'},
    {label: '', translateKey: 'feederListHistory.breadcrumb.history'},
  ]);

  readonly infoItems = computed<HistoryInfoItem[]>(() => {
    this.translationChange();
    const truncate = (s: string, max = 50) => s.length > max ? s.slice(0, max) + '…' : s;
    return [
      {labelKey: 'feederListHistory.info.partNumber', value: truncate(this.partNumber())},
      {labelKey: 'feederListHistory.info.grupo',       value: truncate(this.navState.grupo)},
      {labelKey: 'feederListHistory.info.statusAtual', value: this.statusFormatPipe.transform(this.navState.statusAtual)},
    ];
  });

  readonly activeSortForTable = computed(() => ({
    [this.sortColumnKey()]: this.sortDirection(),
  }));

  readonly activeFilters = computed(() => ({
    startDate: this.formatDateTimeForBackend(
      this.selectedPeriodData().startDate,
      (this.selectedPeriodData().startTime ?? '00:00') + ':00'
    ),
    endDate: this.formatDateTimeForBackend(
      this.selectedPeriodData().endDate,
      (this.selectedPeriodData().endTime ?? '23:59') + ':59'
    ),
  }));

  readonly inputDateForm = computed(() => {
    const start = this.formatDateTimeForm(this.activeFilters().startDate);
    const end = this.formatDateTimeForm(this.activeFilters().endDate);
    return start && end ? `${start}  |  ${end}` : '';
  });

  readonly hasActiveDateFilter = computed(() =>
    !!(this.activeFilters().startDate || this.activeFilters().endDate)
  );

  readonly tableData = computed<TableData[]>(() => {
    this.translationChange();
    const search = this.searchTerm().toLowerCase().trim();
    const items = this.allHistoryItems().map(item => this.mapToHistoryTableRow(item));
    if (!search) return items;
    return items.filter(row => (row['message'] as string).toLowerCase().includes(search));
  });

  readonly columns = toSignal(
    combineLatest([
      this.translate.stream('feederListHistory.columns.action'),
      this.translate.stream('feederListHistory.columns.version'),
      this.translate.stream('feederListHistory.columns.dateTime'),
      this.translate.stream('feederListHistory.columns.user'),
    ]).pipe(
      map(([action, version, dateTime, user]) => [
        {key: 'message',      label: action,   type: 'text',      width: '30%'},
        {key: 'version',      label: version,  type: 'text',      width: '15%'},
        {key: 'revisionDate', label: dateTime, type: 'date-time', width: '30%', sortable: true},
        {key: 'register',     label: user,     type: 'text',      width: '25%'},
      ] as TableColumn[])
    ),
    {initialValue: [] as TableColumn[]}
  );

  readonly notFoundTxt = toSignal(
    this.translate.stream('feederListHistory.noResults'),
    {initialValue: ''}
  );

  ngOnInit(): void {
    this.load();
  }

  ngOnDestroy(): void {
    this.removeDocumentClickListener();
  }

  onSearchChange(value: string): void {
    this.searchInput.set(value);
  }

  handleApplyFilters(period?: PeriodData): void {
    this.selectedPeriodData.set(this.buildPeriodData(period));
    this.pageIndex.set(0);
    this.closeDropdown();
    this.load();
  }

  onClearDates(): void {
    this.selectedPeriodData.set({});
    this.pageIndex.set(0);
    this.closeDropdown();
    this.load();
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

  onPageChange(e: {pageIndex: number; pageSize: number}): void {
    this.pageIndex.set(e.pageIndex);
    this.pageSize.set(e.pageSize);
    this.load();
  }

  onSortChanged(event: {key: string; direction: string}): void {
    if (event.direction === 'clear') {
      this.sortColumnKey.set('revisionDate');
      this.sortDirection.set('desc');
    } else {
      this.sortColumnKey.set(event.key);
      this.sortDirection.set(event.direction as 'asc' | 'desc');
    }
    this.pageIndex.set(0);
    this.load();
  }

  goBack(): void {
    this.router.navigate(['/change-over-control/feeder-list']);
  }

  private load(): void {
    this.isLoading.set(true);
    const {startDate, endDate} = this.activeFilters();
    this.feederListService
      .getFeederListHistoryFull(
        this.partNumber(),
        this.pageIndex(),
        this.pageSize(),
        `${this.sortColumnKey()},${this.sortDirection()}`,
        startDate || undefined,
        endDate   || undefined
      )
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.isLoading.set(false))
      )
      .subscribe({
        next: response => {
          this.allHistoryItems.set(response.content);
          this.totalElements.set(response.totalElements);
        },
        error: () => {
          this.toastService.showError(this.translate.instant('messages.error.loadFeederListHistoryFailed'));
        },
      });
  }


  private mapToHistoryTableRow(item: FeederListHistoryItem): TableData {
    return {
      message:      this.messageTranslator.translateMessage(item.message),
      version:      this.formatVersion(item),
      revisionDate: item.revisionDate,
      register:     item.register || item.user
    };
  }

  private formatVersion(item: FeederListHistoryItem): string {
    const raw = item.version;
    if (!raw) return '-';
    const cleaned = raw.replace(/^Vers[aã]o\s*/i, '').trim();
    const num = parseInt(cleaned, 10);
    if (isNaN(num)) return cleaned;
    const padded = String(num).padStart(2, '0');
    const isBOM = /^BOM\s/i.test(item.message ?? '');
    return isBOM ? `B${padded}` : `F${padded}`;
  }


  private buildPeriodData(period?: PeriodData): PeriodData {
    return {
      startDate: period?.startDate ?? new Date(),
      endDate:   period?.endDate   ?? new Date(),
      startTime: period?.startTime ?? '00:00',
      endTime:   period?.endTime   ?? '23:59',
    };
  }

  // garante que o listener do documento é sempre removido ao fechar o dropdown
  private closeDropdown(): void {
    this.activeDate.set(false);
    this.removeDocumentClickListener();
  }

  private addDocumentClickListener(): void {
    this.removeDocumentClickListener();
    const listener: EventListener = (event: Event) => {
      const clickedElement = event.target as HTMLElement;
      const containerPeriod = document.querySelector('.container-period');
      if (containerPeriod && !containerPeriod.contains(clickedElement) &&
        !this.isDatePickerClick(clickedElement)) {
        this.closeDropdown();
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


  private formatDateTimeForBackend(date: Date | null | undefined, time: string | null | undefined): string {
    if (!date || !time) return '';
    return `${this.toISODateString(date)}T${time}`;
  }


  private toISODateString(date: Date): string {
    const year  = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day   = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }


  private formatDateTimeForm(dateTime: string | undefined): string | undefined {
    if (!dateTime?.includes('T')) return undefined;
    const [date, time]       = dateTime.split('T');
    const [year, month, day] = date.split('-');
    const [hours, minutes]   = time.split(':');
    return `${day}/${month}/${year} às ${hours}h${minutes}`;
  }
}
