import {
  Component,
  computed,
  effect,
  inject,
  input,
  InputSignal,
  OnInit,
  output,
  signal,
  ViewChild
} from '@angular/core';
import {NgxMatTimepickerModule} from 'ngx-mat-timepicker';
import {MatFormFieldModule} from '@angular/material/form-field';
import {FormControl, ReactiveFormsModule} from '@angular/forms';
import {MatIcon} from '@angular/material/icon';
import {NgClass} from '@angular/common';
import {MatInput} from '@angular/material/input';
import {MatDatepickerModule, MatDateRangePicker} from '@angular/material/datepicker';
import {TranslatePipe} from '@ngx-translate/core';
import {DateAdapter, MAT_DATE_FORMATS, MAT_DATE_LOCALE} from '@angular/material/core';
import {LangService} from '../../../services/lang-service';


export const CUSTOM_DATE_FORMATS = {
  parse: {
    dateInput: 'DD/MM/YYYY',
  },
  display: {
    dateInput: 'DD/MM/YYYY',
    monthYearLabel: 'MMM YYYY',
    dateA11yLabel: 'DD/MM/YYYY',
    monthYearA11yLabel: 'MMMM YYYY'
  }
};

export const CUSTOM_DATE_FORMATS_EN = {
  parse: {
    dateInput: 'MM/DD/YYYY',
  },
  display: {
    dateInput: 'MM/DD/YYYY',
    monthYearLabel: 'MMM YYYY',
    dateA11yLabel: 'MM/DD/YYYY',
    monthYearA11yLabel: 'MMMM YYYY'
  }
};

/**
 * Data structure that represents a complete period selection with optional date and time ranges.
 * Used for passing period filter data between components and maintaining filter state.
 *
 * @interface PeriodData
 */

export interface PeriodData {
  startDate?: Date | null;
  endDate?: Date | null;
  startTime?: string | null;
  endTime?: string | null;
}

@Component({
  selector: 'app-filter-period',
  imports: [
    MatFormFieldModule,
    NgxMatTimepickerModule,
    MatDatepickerModule,
    ReactiveFormsModule,
    MatIcon,
    NgClass,
    MatInput,
    TranslatePipe
  ],
  providers: [
    {
      provide: MAT_DATE_LOCALE,
      useFactory: () => {
        const langService = inject(LangService);
        return langService.currentLanguage() === 'en' ? 'en-US' : 'pt-BR';
      },
      deps: [LangService]
    },
    {
      provide: MAT_DATE_FORMATS,
      useFactory: () => {
        const langService = inject(LangService);
        return langService.currentLanguage() === 'en' ? CUSTOM_DATE_FORMATS_EN : CUSTOM_DATE_FORMATS;
      },
      deps: [LangService]
    }
  ],
  templateUrl: './filter-period.html',
  styleUrl: './filter-period.scss'
})
export class FilterPeriod implements OnInit {
  private langService = inject(LangService);
  private dateAdapter = inject(DateAdapter);

  /**
   * A comprehensive date and time range filter component that provides period selection
   * functionality with separate date and time controls. It combines Angular Material's
   * datepicker with ngx-mat-timepicker to enable precise temporal filtering with start/end
   * date selection and optional time specification for enhanced filtering granularity.
   * `FilterPeriod`
   */
  /**
   * Initial period data used for component setup and default values configuration
   */

  readonly initialData = input<PeriodData>({});
  /**
   * Selected period data to restore/persist from previous session or filter state
   */
  readonly selectedPeriodData = input<PeriodData>({});
  readonly xIconColor: InputSignal<string> = input<string>("#666");


  /**
   * Emits the current period selection containing start/end dates and times whenever
   * any date or time control value changes, providing real-time period data updates
   * to parent components for filtering operations
   */

  readonly periodDataOutput = output<PeriodData>();
  readonly clearDatesOutput = output();
  isButtonActive = input(false);
  /** @ignore */
  protected startDateControl = new FormControl<Date | null>(null);
  protected endDateControl = new FormControl<Date | null>(null);
  protected startTimeControl = new FormControl<string | null>('');

  protected endTimeControl = new FormControl<string | null>('');
  /** @ignore */
  private currentPeriodData = signal<PeriodData>({});


  constructor() {
    effect(() => {
      const selectedData = this.selectedPeriodData();

      if (selectedData && Object.keys(selectedData).length > 0) {
        this.applyPeriodDataToControls(selectedData);
      }
    });
    effect(() => {
      const currentLang = this.langService.currentLanguage();
      const locale = currentLang === 'en' ? 'en-US' : 'pt-BR';
      this.dateAdapter.setLocale(locale);
    });
  }

  ngOnInit() {
    this.startDateControl.valueChanges.subscribe((startDate) => {
      this.handleStartDateChange(startDate);
    });
    this.endDateControl.valueChanges.subscribe(() => this.emitPeriodChange());
    this.startTimeControl.valueChanges.subscribe(() => this.emitPeriodChange());
    this.endTimeControl.valueChanges.subscribe(() => this.emitPeriodChange());
  }

  protected onDatePickerClosed() {
    const startDate = this.startDateControl.value;
    const endDate = this.endDateControl.value;
    if (startDate && !endDate) {
      this.endDateControl.setValue(new Date());
    }
  }

  protected hasAnyValue = computed(() => {
    const currentData = this.currentPeriodData();
    return !!(
      currentData.startDate ||
      currentData.endDate ||
      (currentData.startTime && currentData.startTime.trim() !== '') ||
      (currentData.endTime && currentData.endTime.trim() !== '')
    );
  });

  protected hasAnyFormValue = computed(() => {
    const startDate = this.startDateControl.value;
    const endDate = this.endDateControl.value;
    const startTime = this.startTimeControl.value;
    const endTime = this.endTimeControl.value;

    return !!(
      startDate ||
      endDate ||
      (startTime && startTime.trim() !== '') ||
      (endTime && endTime.trim() !== '')
    );
  });

  private handleStartDateChange(startDate: Date | null): void {
    const endDate = this.endDateControl.value;
    const endTimeControl = this.endTimeControl.value;

    if (startDate && !endDate) {
      this.endDateControl.setValue(startDate, {emitEvent: false});
      this.endTimeControl.setValue('23:59', {emitEvent: false});
      if (!endTimeControl || endTimeControl.trim() === '') {
        this.endTimeControl.setValue('23:59', {emitEvent: false});
      }
    }

    this.emitPeriodChange();
  }

  private applyPeriodDataToControls(data: PeriodData): void {

    if (data.startDate !== this.startDateControl.value || data.startTime !== this.startTimeControl.value) {
      this.startDateControl.setValue(data.startDate || null, {emitEvent: false});
      this.startTimeControl.setValue(data.startTime || '', {emitEvent: false});
      this.endDateControl.setValue(data.endDate || null, {emitEvent: false});
      this.endTimeControl.setValue(data.endTime || '', {emitEvent: false});
    }
  }

  /** @ignore */
  private emitPeriodChange(): void {
    const periodData: PeriodData = {
      startDate: this.startDateControl.value,
      endDate: this.endDateControl.value,
      startTime: this.startTimeControl.value,
      endTime: this.endTimeControl.value
    };
    this.currentPeriodData.set(periodData);
    this.periodDataOutput.emit(periodData);
  }

  readonly applyFilters = output<PeriodData>();
  readonly clearFilters = input<void>();

  protected onApplyFilters() {
    this.applyFilters.emit(this.currentPeriodData());
  }

  /** @ignore */
  clearStartTime(): void {
    this.startTimeControl.setValue(null);
  }

  /** @ignore */
  clearEndTime(): void {
    this.endTimeControl.setValue(null);
  }

  /** @ignore */
  clearAll(): void {
    this.startDateControl.setValue(null);
    this.endDateControl.setValue(null);
    this.startTimeControl.setValue('');
    this.endTimeControl.setValue('');
    this.clearDatesOutput.emit();
  }

  clearDate() {
    this.startDateControl.setValue(null);
    this.endDateControl.setValue(null);
    // this.clearDatesOutput.emit();
  }

  /**@ignore*/
  clearDates(): void {
    this.startDateControl.setValue(null);
    this.endDateControl.setValue(null);
    this.startTimeControl.setValue('');
    this.endTimeControl.setValue('');
    this.clearDatesOutput.emit();
  }

  // ViewChild para acessar o date picker
  @ViewChild('picker') picker!: MatDateRangePicker<Date>;

  onDateFieldClick(event: MouseEvent): void {
    // Verificar se o clique foi no ícone de limpar para não interferir
    const target = event.target as HTMLElement;
    if (target.closest('mat-icon[matSuffix]')) {
      return; // Não abrir o picker se clicou no ícone de limpar
    }

    // Abrir o date picker
    if (this.picker && !this.picker.opened) {
      this.picker.open();
    }
  }

  protected readonly alert = alert;

  readonly maxDate = computed(() => {
    return this.minDate() ? null : new Date();
  });

  readonly minDate = input<Date>();
  readonly hasTimesPicker = input(true);
  readonly showClearButton = input(true);
  readonly disabledDateRange = input(false);
  readonly label = input<string>('')
}
