import {ChangeDetectionStrategy, Component, input, OnDestroy, output, signal} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInput} from '@angular/material/input';
import {MatDatepickerToggle} from '@angular/material/datepicker';
import {MatIconModule} from '@angular/material/icon';
import {AppPageHeaderComponent} from '../../shared/components/app-page-header/app-page-header.component';
import {AppTableComponent, TableColumn, TableData} from '../app-table/app-table.component';
import {AppHistoryInfoCardComponent, HistoryInfoItem} from '../app-history-info-card/app-history-info-card';
import {BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {FilterPeriod, PeriodData} from '../../shared/filter/filter-period/filter-period';

@Component({
  selector: 'app-history',
  standalone: true,
  imports: [
    AppPageHeaderComponent,
    AppTableComponent,
    AppHistoryInfoCardComponent,
    FilterPeriod,
    TranslatePipe,
    MatFormFieldModule,
    MatInput,
    MatDatepickerToggle,
    MatIconModule,
  ],
  templateUrl: './app-history.html',
  styleUrl: './app-history.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AppHistoryComponent implements OnDestroy {
  readonly breadcrumbs        = input.required<BreadcrumbItem[]>();
  readonly title              = input.required<string>();
  readonly searchPlaceholder  = input<string>('');
  readonly infoItems          = input.required<HistoryInfoItem[]>();
  readonly columns            = input.required<TableColumn[]>();
  readonly tableData          = input.required<TableData[]>();
  readonly totalElements      = input<number>(0);
  readonly pageSize           = input<number>(10);
  readonly pageIndex          = input<number>(0);
  readonly isLoading          = input<boolean>(false);
  readonly notFoundText       = input<string>('');
  readonly activeSortForTable = input<Record<string, string>>({});

  readonly showPeriodFilter    = input<boolean>(false);
  readonly selectedPeriodData  = input<PeriodData>({});
  readonly inputDateForm       = input<string>('');
  readonly hasActiveDateFilter = input<boolean>(false);

  readonly searchChange = output<string>();
  readonly pageChange   = output<{pageIndex: number; pageSize: number}>();
  readonly sortChange   = output<{key: string; direction: string}>();
  readonly back         = output<void>();
  readonly applyFilters = output<PeriodData>();
  readonly clearDates   = output<void>();

  readonly activeDate = signal(false);

  private documentClickListener: EventListener | null = null;

  toggleDropdown(event: MouseEvent): void {
    event.stopPropagation();
    const target = event.target as HTMLElement;
    if (target.classList.contains('clear-icon')) return;
    if (target.tagName.toLowerCase() === 'mat-label') return;
    this.activeDate.update(open => {
      if (!open) this.addDocumentClickListener();
      else this.removeDocumentClickListener();
      return !open;
    });
  }

  handleApplyFilters(period: PeriodData): void {
    this.applyFilters.emit(period);
    this.closeDropdown();
  }

  onClearDates(): void {
    this.clearDates.emit();
    this.closeDropdown();
  }

  ngOnDestroy(): void {
    this.removeDocumentClickListener();
  }

  private closeDropdown(): void {
    this.activeDate.set(false);
    this.removeDocumentClickListener();
  }

  private addDocumentClickListener(): void {
    this.removeDocumentClickListener();
    const listener: EventListener = (event: Event) => {
      const clicked = event.target as HTMLElement;
      const container = document.querySelector('.container-period');
      if (container && !container.contains(clicked) && !this.isDatePickerClick(clicked)) {
        this.closeDropdown();
      }
    };
    this.documentClickListener = listener;
    document.addEventListener('click', listener);
  }

  private isDatePickerClick(element: HTMLElement): boolean {
    const excluded = [
      'mat-calendar', 'mat-calendar-body', 'mat-calendar-body-cell',
      'ngx-mat-timepicker', 'ngx-mat-timepicker-dialog', 'mat-datepicker',
      'mat-datepicker-content', 'cdk-overlay-container', 'mat-dialog-container',
    ];
    return excluded.some(cls =>
      element.classList?.contains(cls) || element.closest(`.${cls}`) !== null
    );
  }

  private removeDocumentClickListener(): void {
    if (this.documentClickListener) {
      document.removeEventListener('click', this.documentClickListener);
      this.documentClickListener = null;
    }
  }
}
