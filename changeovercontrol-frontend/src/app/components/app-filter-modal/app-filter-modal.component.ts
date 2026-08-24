import {CommonModule} from '@angular/common';
import {ChangeDetectionStrategy, Component, computed, Inject, inject, input, OnInit, signal} from '@angular/core';
import {AppTitleComponent} from '../app-tittle/app-title.component';
import {AppSubtitleFilter} from '../app-subtitle-filter/app-subtitle-filter';
import {MatChipsModule} from '@angular/material/chips';
import {MatSelectModule} from '@angular/material/select';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {MatCheckboxModule} from '@angular/material/checkbox';
import {MatDatepickerModule} from '@angular/material/datepicker';
import {MatInputModule} from '@angular/material/input';
import {MatNativeDateModule} from '@angular/material/core';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';
import {MatButtonToggleChange, MatButtonToggleModule} from '@angular/material/button-toggle';
import {FilterPriority} from '../../shared/filter/filter-priority/filter-priority';
import {NgxMatTimepickerModule} from 'ngx-mat-timepicker';
import {WorkOrderService} from '../../services/work-order-service';
import {UI_MESSAGES} from '../../constants/ui-messages.constants';
import {MAT_DIALOG_DATA, MatDialogModule, MatDialogRef} from '@angular/material/dialog';
import {min} from 'rxjs';
import {FilterPeriod, PeriodData} from '../../shared/filter/filter-period/filter-period';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {LangService} from '../../services/lang-service';
import {GenericDropdownComponent} from '../../shared/filter/generic-dropdown/generic-dropdown';


export interface SmtLine {
  id: string;
  name: string;
  completed: boolean;
}

export interface FilterPayload {
  priorities?: number[];
  partNumbers?: string[];
  smtLines?: string[];
  statuses?: string[];
  startDate?: string;
  endDate?: string;
  startTime?: string;
  endTime?: string;
  types?: string[];
}

/**
 * Component used as a modal, triggered through a dialog opening in the parent component. When opened, the component
 * loads the current system filters and displays them on the screen.
 */
@Component({
  selector: 'app-filter-modal',
  standalone: true,
  imports: [
    MatDialogModule,
    FilterPriority,
    AppTitleComponent,
    NgxMatTimepickerModule,
    CommonModule,
    AppSubtitleFilter,
    MatChipsModule,
    MatSelectModule,
    MatFormFieldModule,
    MatButtonToggleModule,
    MatIconModule,
    MatButtonModule,
    MatCheckboxModule,
    MatDatepickerModule,
    MatInputModule,
    MatNativeDateModule,
    ReactiveFormsModule,
    FormsModule,
    FilterPeriod,
    TranslatePipe,
    GenericDropdownComponent
  ],
  templateUrl: './app-filter-modal.component.html',
  styleUrl: './app-filter-modal.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})

export class AppFilterModalComponent implements OnInit {
  private translate = inject(TranslateService);
  private langService = inject(LangService);
  selectedPeriodData = signal<PeriodData>({});

  protected showPriority: boolean = true;
  protected showStatus: boolean = true;
  protected showPeriod: boolean = true;
  protected showType: boolean = true;

  /**
   * Injeção das funções de dialog como(close, afterClosed, beforeClosed) e dados passados pelo pai(data)
   * @param dialogRef
   * @param data.
   */

  constructor(
    public dialogRef: MatDialogRef<AppFilterModalComponent>,
    @Inject(MAT_DIALOG_DATA) public data: any
  ) {
    if (this.data) {
      // Verificação para viewStatus
      if (typeof this.data.viewStatus === 'boolean') {
        this.showStatus = this.data.viewStatus;
      }

      // Verificação para viewPriority
      if (typeof this.data.viewPriority === 'boolean') {
        this.showPriority = this.data.viewPriority;
      }

      // Verificação para viewPeriod
      if (typeof this.data.viewPeriod === 'boolean') {
        this.showPeriod = this.data.viewPeriod;
      }

      // Verificação para viewType
      if (typeof this.data.viewType === 'boolean') {
        this.showType = this.data.viewType;
      }
    }

  }

  /**@ignore*/
  currentFilters = input<FilterPayload | null>(null);
  partnumbers = input<string[]>([]);
  workOrderService = inject(WorkOrderService);
  readonly messages = UI_MESSAGES;
  viewStatus = input<boolean>(true);
  viewPriority = input<boolean>(true);
  viewType = input<boolean>(true);
  viewPeriod = input<boolean>(true);

  isClosing = false;

  /**@ignore*/
  selectedPriorities = signal<number[]>([]);
  selectedPartNumbers = signal<string[]>([]);
  selectedLinesType = signal<string[]>([]);
  selectedSmtLines = signal<string[]>([]);
  selectedStatuses = signal<string[]>([]);

  /**@ignore*/
  readonly smtLines = signal<SmtLine[]>([]);
  statusListOptions = signal<string[]>([]);
  partNumberOptions = signal<String[]>([]);
  typeLineOptions = signal<String[]>([]);
  readonly statusOptions = computed(() => {
    this.langService.currentLanguage();
    return this.statusListOptions().map(key => ({
      key,
      label: this.translate.instant(`status.${key}`)
    }));
  });

  priorityOptions = computed(() => {
    this.langService.currentLanguage();
    return [
      "1", "2", "3", "4", "5", "6", "7", "8", "9",
      this.translate.instant('filters.priority.noPriority')
    ];
  });


  /**
   * Loads all part numbers registered in the system to list as options in the filter auto-complete.
   * get url(/work-orders/get-part-numbers`)
   */
  public loadPartNumbers(): void {
    this.partNumberOptions.set(this.data.partNumbers);
    this.statusListOptions.set(this.data.statusList);
  }

  private loadTypeLineOptions(): void {
    if (this.data.type && Array.isArray(this.data.type)) {
      this.typeLineOptions.set(this.data.type);
    }
  }

  public loadSmtLines(): void {
    this.smtLines.set(this.data.smtLines);
  }

  /**
   * @ignore
   */
  ngOnInit() {
    this.loadTypeLineOptions();
    this.loadPartNumbers();
    this.loadSmtLines();
    this.applySavedSmtSelections()

    setTimeout(() => {
      this.restoreFilters();
    }, 100);
  }

  /**restoreFilters

   * @ignore
   */
  onPrioritiesSelected(priorities: number[]) {
    this.selectedPriorities.set(priorities);
  }

  /**
   * Handles period data changes from the filter-period component
   */
  onPeriodDataChange(periodData: PeriodData): void {
    this.selectedPeriodData.set(periodData);
  }

  /**@ignore*/
  onIndividualToggleStatus(statusKey: string, event: MatButtonToggleChange) {
    const isChecked = event.source.checked;

    if (isChecked) {
      const current = this.selectedStatuses();
      if (!current.includes(statusKey)) {
        this.selectedStatuses.set([...current, statusKey]);
      }
    } else {
      this.selectedStatuses.set(this.selectedStatuses().filter(s => s !== statusKey));
    }
  }

  /**@ignore*/
  isStatusSelected(statusKey: string): boolean {
    return this.selectedStatuses().includes(statusKey);
  }


  /** @ignore*/
  private applySavedSmtSelections(): void {
    const filters = this.data?.currentFilters || this.currentFilters();
    if (filters?.smtLines && filters.smtLines.length > 0) {
      this.smtLines.update(smtLines =>
        smtLines.map(smtLine => ({
          ...smtLine,
          completed: filters.smtLines!.includes(smtLine.name)
        }))
      );
      this.selectedSmtLines.set(filters.smtLines);
    }
  }

  /**@ignore*/
  onSmtLinesChange(smtLineId: string, completed: boolean): void {
    this.smtLines.update(smtLines =>
      smtLines.map(lineSmt =>
        lineSmt.id === smtLineId ? {...lineSmt, completed} : lineSmt
      )
    );
    const selectedLines = this.smtLines()
      .filter(smtLine => smtLine.completed)
      .map(smtLine => smtLine.name);

    this.selectedSmtLines.set(selectedLines);
  }

  /**
   * @ignore
   */
  private combineDateAndTime(date: Date | null | undefined, time: string | null | undefined, isEndTime: boolean = false): Date | null {
    const safeDate = date ?? null;
    const safeTime = time ?? null;

    if (!safeDate && (!safeTime || safeTime.trim() === '')) {
      return null;
    }
    if (!safeDate && safeTime && safeTime.trim() !== '') {
      const currentDate = new Date();
      const [hours, minutes] = safeTime.split(':').map(Number);

      if (isNaN(hours) || isNaN(minutes)) {
        console.warn('Formato de hora inválido:', safeTime);
        return null;
      }

      currentDate.setHours(hours, minutes, 0, 0);
      return currentDate;
    }
    if (safeDate && (!safeTime || safeTime.trim() === '')) {
      const combined = new Date(safeDate);
      if (isEndTime) {
        combined.setHours(23, 59, 59);
      } else {
        combined.setHours(0, 0, 0);
      }
      return combined;

    }

    const [hours, minutes] = time!.split(':').map(Number);

    if (isNaN(hours) || isNaN(minutes)) {
      console.warn('Formato de hora inválido:', time);

      const combined = new Date(date!);
      combined.setHours(0, 0, 0, 0);
      return combined;
    }

    const combined = new Date(date!);
    combined.setHours(hours, minutes, 0, 0);

    return combined;
  }

  /**@ignore*/
  private getStartDateTime(): Date | null {
    const periodData = this.selectedPeriodData();
    return this.combineDateAndTime(periodData.startDate, periodData.startTime, false);
  }

  /**@ignore*/
  private getEndDateTime(): Date | null {
    const periodData = this.selectedPeriodData();
    return this.combineDateAndTime(periodData.endDate, periodData.endTime, true);
  }

  /**@ignore*/
  private formatDateTimeForBackend(dateTime: Date | null): string | undefined {
    if (!dateTime) return undefined;
    const year = dateTime.getFullYear();
    const month = String(dateTime.getMonth() + 1).padStart(2, '0');
    const day = String(dateTime.getDate()).padStart(2, '0');
    const hours = String(dateTime.getHours()).padStart(2, '0');
    const minutes = String(dateTime.getMinutes()).padStart(2, '0');
    const seconds = String(dateTime.getSeconds()).padStart(2, '0');

    return `${year}-${month}-${day}T${hours}:${minutes}:${seconds}`;

  }

  /**@ignore*/
  private isDateRangeValid(): boolean {
    const startDateTime = this.getStartDateTime();
    const endDateTime = this.getEndDateTime();
    if (!startDateTime || !endDateTime) return true;
    return startDateTime <= endDateTime;
  }

  /**@ignore*/
  onPartNumbersChange(value: string[]) {
    this.selectedPartNumbers.set(value);
  }

  /**@ignore*/
  onLineTypeChange(selectedTypes: string[]): void {
    this.selectedLinesType.set(selectedTypes);
  }

  /**
   * Check if period data has any selected values
   */
  private hasSelectedPeriodData(): boolean {
    const periodData = this.selectedPeriodData();
    return !!(periodData.startDate || periodData.endDate || periodData.startTime || periodData.endTime);
  }

  /**@ignore*/
  hasAnyFilterSelected(): boolean {
    const hasPeriodData = this.hasSelectedPeriodData();
    return (
      this.selectedPriorities().length > 0 ||
      this.selectedStatuses().length > 0 ||
      this.selectedPartNumbers().length > 0 ||
      this.selectedSmtLines().length > 0 ||
      this.selectedLinesType().length > 0 ||
      hasPeriodData
    );
  }

  /**@ignore*/
  onApplyFilters() {
    if (!this.isDateRangeValid()) {
      return;
    }
    const startDateTime = this.getStartDateTime();
    const endDateTime = this.getEndDateTime();

    const filters: FilterPayload = {
      priorities: this.selectedPriorities(),
      partNumbers: this.selectedPartNumbers(),
      smtLines: this.selectedSmtLines(),
      statuses: this.selectedStatuses(),
      startDate: this.formatDateTimeForBackend(startDateTime),
      endDate: this.formatDateTimeForBackend(endDateTime),
      types: this.selectedLinesType(),
    };
    const payload = {
      wofilters: filters
    };
    this.afterCloseFilter(payload);
  }


  /**@ignore*/
  private restoreFilters() {
    const filters = this.data?.currentFilters || this.currentFilters();

    if (!filters) return;

    if (filters.types && filters.types.length > 0) {
      this.selectedLinesType.set(filters.types);
    }

    if (filters.priorities && filters.priorities.length > 0) {
      this.selectedPriorities.set(filters.priorities);
    }

    if (filters.partNumbers && filters.partNumbers.length > 0) {
      this.selectedPartNumbers.set(filters.partNumbers);
    }

    if (filters.smtLines && filters.smtLines.length > 0) {
      this.selectedSmtLines.set(filters.smtLines);
    }

    if (filters.statuses && filters.statuses.length > 0) {
      this.selectedStatuses.set(filters.statuses);
    }
    // Restore period data
    if (filters.startDate && filters.startDate.length > 0 || filters.endDate) {
      const periodData: PeriodData = {};
      if (filters.startDate) {
        const startDate = new Date(filters.startDate);
        periodData.startDate = startDate;
        const startHour = String(startDate.getHours()).padStart(2, '0');
        const startMinute = String(startDate.getMinutes()).padStart(2, '0');
        const time = `${startHour}:${startMinute}`
        periodData.startTime = time;
      }

      if (filters.endDate) {
        const endDate = new Date(filters.endDate);
        periodData.endDate = endDate;
        const endHour = String(endDate.getHours()).padStart(2, '0');
        const endMinute = String(endDate.getMinutes()).padStart(2, '0');
        const time = `${endHour}:${endMinute}`
        periodData.endTime = time;
      }
      this.selectedPeriodData.set(periodData);
    }
  }

  /**@ignore*/
  afterCloseFilter(result?: any) {
    if (this.isClosing) {
      return;
    }
    this.isClosing = true;

    const modal = document.querySelector('.filter-modal');
    if (modal) {
      modal.classList.add('closing');
    }
    setTimeout(() => {
      this.dialogRef.close(result);
    }, 400);

  }

  /**@ignore*/
  onClearFilters() {
    this.selectedPriorities.set([]);
    this.selectedStatuses.set([]);
    this.selectedPartNumbers.set([]);
    this.selectedSmtLines.set([]);
    this.selectedLinesType.set([]);
    this.selectedPeriodData.set({});

    this.smtLines.update(smtLines =>
      smtLines.map(smtLine => ({...smtLine, completed: false}))
    );
    this.afterCloseFilter(null);
  }

  /**@ignore*/
  protected readonly min = min;
}
