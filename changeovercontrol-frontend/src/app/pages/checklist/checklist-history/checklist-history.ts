import {ChangeDetectionStrategy, Component, computed, DestroyRef, inject, OnInit, signal,} from '@angular/core';
import {DatePipe, Location} from '@angular/common';
import {ActivatedRoute} from '@angular/router';
import {finalize} from 'rxjs';
import {debounceTime, distinctUntilChanged} from 'rxjs/operators';
import {TranslateService} from '@ngx-translate/core';
import {takeUntilDestroyed, toObservable, toSignal} from '@angular/core/rxjs-interop';
import {AppHistoryComponent} from '../../../components/app-history/app-history';
import {HistoryInfoItem} from '../../../components/app-history-info-card/app-history-info-card';
import {TableColumn, TableData} from '../../../components/app-table/app-table.component';
import {BreadcrumbItem} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {ChecklistHistoryItem, ChecklistService} from '../../../services/checklist/checklist-service';
import {NotificationService} from '../../../services/notification-service';
import {StatusFormatPipe} from '../../../shared/pipes/status-format-pipe';
import {PeriodData} from '../../../shared/filter/filter-period/filter-period';
import {LangService} from '../../../services/lang-service';

interface NavigationState {
  templateName?: string;
  status?: string;
  version?: number;
}

@Component({
  selector: 'app-checklist-history',
  standalone: true,
  imports: [AppHistoryComponent],
  templateUrl: './checklist-history.html',
  styleUrl: './checklist-history.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [StatusFormatPipe, DatePipe],
})
export class ChecklistHistory implements OnInit {
  private readonly route            = inject(ActivatedRoute);
  private readonly location         = inject(Location);
  private readonly checklistService = inject(ChecklistService);
  private readonly toastService     = inject(NotificationService);
  private readonly translate        = inject(TranslateService);
  private readonly statusFormatPipe = inject(StatusFormatPipe);
  private readonly destroyRef       = inject(DestroyRef);
  private readonly datePipe         = inject(DatePipe);
  private readonly langService      = inject(LangService);

  private readonly translationChange = toSignal(this.translate.onLangChange, {initialValue: null});

  private readonly navState: Required<NavigationState> = {
    templateName: (history.state as NavigationState)?.templateName ?? '-',
    status:       (history.state as NavigationState)?.status       ?? '-',
    version:      (history.state as NavigationState)?.version      ?? 0,
  };

  readonly checklistId      = signal(Number(this.route.snapshot.paramMap.get('id') ?? 0));
  readonly isLoading        = signal(false);
  readonly pageSize         = signal(10);
  readonly pageIndex        = signal(0);
  readonly totalElements    = signal(0);
  readonly selectedPeriodData = signal<PeriodData>({});

  private readonly sortColumnKey = signal('revisionDate');
  private readonly sortDirection = signal<'asc' | 'desc'>('desc');
  private readonly searchInput   = signal('');
  private readonly allItems      = signal<ChecklistHistoryItem[]>([]);

  readonly searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(300), distinctUntilChanged()),
    {initialValue: ''}
  );

  readonly breadcrumbs = signal<BreadcrumbItem[]>([
    {label: 'Checklist'},
    {label: '', translateKey: 'checklistHistory.breadcrumb.history'},
  ]);

  readonly infoItems = computed<HistoryInfoItem[]>(() => {
    this.translationChange();
    return [
      {labelKey: 'checklistHistory.info.templateName', value: this.navState.templateName},
      {labelKey: 'checklistHistory.info.statusAtual',  value: this.statusFormatPipe.transform(this.navState.status)},
      {
        labelKey: 'checklistHistory.info.versao',
        value: this.navState.version
          ? `V${String(this.navState.version).padStart(2, '0')}`
          : '-',
      },
    ];
  });

  readonly activeSortForTable = computed(() => ({[this.sortColumnKey()]: this.sortDirection()}));

  readonly activeFilters = computed(() => ({
    startDate: this.formatDateTimeForFilter(
      this.selectedPeriodData().startDate,
      (this.selectedPeriodData().startTime || '00:00') + ':00'
    ),
    endDate: this.formatDateTimeForFilter(
      this.selectedPeriodData().endDate,
      (this.selectedPeriodData().endTime || '23:59') + ':59'
    ),
  }));

  readonly hasActiveDateFilter = computed(() =>
    !!(this.activeFilters().startDate || this.activeFilters().endDate)
  );

  readonly inputDateForm = computed(() => {
    const start = this.formatDateTimeDisplay(this.activeFilters().startDate);
    const end   = this.formatDateTimeDisplay(this.activeFilters().endDate);
    return start && end ? `${start}  |  ${end}` : '';
  });

  readonly tableData = computed<TableData[]>(() => {
    this.translationChange();
    const search = this.searchTerm().toLowerCase().trim();
    const rows = this.allItems().map(item => ({
      message:      item.message ?? '-',
      revisionDate: item.revisionDate,
      register:     item.register || item.user,
    } as TableData));
    if (!search) return rows;
    return rows.filter(row => (row['message'] as string).toLowerCase().includes(search));
  });

  readonly columns = computed<TableColumn[]>(() => [
    {key: 'message',      label: 'checklistHistory.columns.description', type: 'text',      width: '35%'},
    {key: 'revisionDate', label: 'checklistHistory.columns.dateTime',    type: 'date-time', width: '35%', sortable: true},
    {key: 'register',     label: 'checklistHistory.columns.user',        type: 'text',      width: '30%'},
  ]);

  readonly notFoundTxt = toSignal(
    this.translate.stream('checklistHistory.noResults'),
    {initialValue: ''}
  );

  readonly titleSignal = toSignal(
    this.translate.stream('checklistHistory.title'),
    {initialValue: ''}
  );

  readonly searchPlaceholderSignal = toSignal(
    this.translate.stream('checklistHistory.searchPlaceholder'),
    {initialValue: ''}
  );

  ngOnInit(): void {
    this.load();
  }

  onSearchChange(value: string): void {
    this.searchInput.set(value);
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

  handleApplyFilters(period: PeriodData): void {
    this.selectedPeriodData.set({
      startDate: period.startDate || new Date(),
      endDate:   period.endDate   || new Date(),
      startTime: period.startTime || '00:00',
      endTime:   period.endTime   || '23:59',
    });
    this.pageIndex.set(0);
    this.load();
  }

  onClearDates(): void {
    this.selectedPeriodData.set({});
    this.pageIndex.set(0);
    this.load();
  }

  goBack(): void {
    this.location.back();
  }

  private load(): void {
    this.isLoading.set(true);
    const {startDate, endDate} = this.activeFilters();
    this.checklistService
      .getChecklistHistory(
        this.checklistId(),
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
          this.allItems.set(response.content);
          this.totalElements.set(response.totalElements);
        },
        error: () => {
          this.toastService.showError(
            this.translate.instant('checklistHistory.error.loadFailed')
          );
        },
      });
  }

  private formatDateTimeForFilter(date: Date | null | undefined, time: string): string {
    if (!date) return '';
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}T${time}`;
  }

  private formatDateTimeDisplay(dateTime: string | undefined): string | undefined {
    // if (!dateTime) return undefined;
    //
    // const datePart = this.datePipe.transform(
    //   dateTime,
    //   this.langService.dateFormat(),
    //   undefined,
    //   this.langService.locale()
    // );
    // const hourPart = this.datePipe.transform(dateTime, 'HH', undefined, this.langService.locale());
    // const minutePart = this.datePipe.transform(dateTime, 'mm', undefined, this.langService.locale());
    //
    // if (!datePart || !hourPart || !minutePart) return undefined;
    //
    // return `${datePart} ${this.translate.instant('modals.history.at')} ${hourPart}h${minutePart}`;

    if (!dateTime?.includes('T')) return undefined;
    const [date]              = dateTime.split('T');
    const [year, month, day]  = date.split('-');
    return `${day}/${month}/${year}`;
  }
}
