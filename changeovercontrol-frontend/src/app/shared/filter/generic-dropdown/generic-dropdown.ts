import {
  booleanAttribute,
  ChangeDetectorRef,
  Component,
  computed,
  inject,
  input,
  OnInit,
  Optional,
  output,
  Self,
  signal,
  ViewChild
} from '@angular/core';
import {ControlValueAccessor, FormsModule, NgControl, ReactiveFormsModule, Validators} from '@angular/forms';
import {MatIconModule} from '@angular/material/icon';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatSelect, MatSelectModule} from '@angular/material/select';
import {ErrorStateMatcher, MatOptionModule} from '@angular/material/core';
import {MatButtonModule} from '@angular/material/button';
import {CommonModule} from '@angular/common';
import {MatProgressSpinner} from '@angular/material/progress-spinner';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {toSignal} from '@angular/core/rxjs-interop';

// Shows error state when field is dirty or touched
export class InstantErrorMatcher implements ErrorStateMatcher {
  constructor(private ngControl: NgControl) {
  }

  isErrorState(): boolean {
    return !!(this.ngControl?.invalid && (this.ngControl?.touched || this.ngControl?.dirty));
  }
}

@Component({
  selector: 'app-generic-dropdown',
  standalone: true,
  imports: [
    CommonModule, MatIconModule, FormsModule, ReactiveFormsModule,
    MatFormFieldModule, MatSelectModule, MatOptionModule, MatButtonModule, MatProgressSpinner, MatProgressSpinner, TranslatePipe,
  ],
  templateUrl: './generic-dropdown.html',
  styleUrl: './generic-dropdown.scss',
})
export class GenericDropdownComponent<T extends object> implements ControlValueAccessor, OnInit {
  @ViewChild('selectElement') selectElement!: MatSelect;
  showLabel = input(true);
  appearance = input<'outline' | 'fill'>('fill');
  placeholder = input<string>('');
  searchPlaceholder = input<string>('');
  label = input<string>('');
  items = input<T[]>([]);
  isLoadingItems = input<boolean>(false);
  bindLabel = input<keyof T | ((item: T) => any)>();
  bindValue = input<keyof T>();
  searchAttributes = input<(keyof T)[]>([]);
  multiple = input<boolean>(false);
  required = input(false, {transform: booleanAttribute});
  disabled = input<boolean>(false);

  /** When false, hides the internal search input inside the dropdown panel. Default: true. */
  showSearch = input(true, {transform: booleanAttribute});

  /** When true, strips non-digit characters from the search input as the user types. Default: false. */
  numericOnly = input(false, {transform: booleanAttribute});

  /** When true, shows a filter icon prefix that reflects the current selection state. Default: false. */
  showFilterIcon = input(false, {transform: booleanAttribute});

  /** When true, shows Aplicar/Limpar buttons and defers form update until Aplicar is clicked. Default: false. */
  showActionButtons = input(false, {transform: booleanAttribute});

  /** When false, disables pagination and shows all items at once. Default: true. */
  limitItems = input(true, {transform: booleanAttribute});

  /** When false, hides the clear (×) icon button. Default: true. */
  showClearIcon = input(true, {transform: booleanAttribute});

  private readonly translate = inject(TranslateService);
  private readonly langChange = toSignal(this.translate.onLangChange, {initialValue: null});

  readonly effectivePlaceholder = computed(() => {
    this.langChange();
    return this.placeholder() || this.translate.instant('genericDropdown.placeholder');
  });

  readonly effectiveSearchPlaceholder = computed(() => {
    this.langChange();
    return this.searchPlaceholder() || this.translate.instant('genericDropdown.searchPlaceholder');
  });

  searchChange = output<string>();
  searchTerm = signal<string>('');
  internalValue = signal<any>(null);
  private readonly appliedValue = signal<any>(null);

  private readonly pageSize = signal(10);
  private readonly currentPage = signal(0);
  private internalDisabled = signal<boolean>(false);

  readonly isDisabled = computed(() => this.disabled() || this.internalDisabled());


  matcher!: ErrorStateMatcher;

  constructor(
    @Optional() @Self() public ngControl: NgControl,
    private cdr: ChangeDetectorRef
  ) {
    if (this.ngControl) {
      this.ngControl.valueAccessor = this;
      this.matcher = new InstantErrorMatcher(this.ngControl);
    }
  }

  ngOnInit(): void {
  }

  onChange: any = () => {
  };
  onTouched: any = () => {
  };

  writeValue(value: any): void {
    this.internalValue.set(value);
    this.appliedValue.set(value);
    this.cdr.markForCheck();
  }

  registerOnChange(fn: any): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: any): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.internalDisabled.set(isDisabled);
    this.cdr.markForCheck();
  }


  getLabel(item: T): string {
    const labelConfig = this.bindLabel();
    if (typeof labelConfig === 'function') return labelConfig(item);
    return labelConfig ? String(item[labelConfig as keyof T] ?? '') : String(item);
  }

  getValue(item: T): any {
    const valueKey = this.bindValue();
    return valueKey ? item[valueKey as keyof T] : item;
  }

  get isRequired(): boolean {
    return this.required() || (this.ngControl?.control?.hasValidator(Validators.required) ?? false);
  }

  private readonly allFilteredItems = computed(() => {
    const term = this.searchTerm().toLowerCase().trim();
    if (!term) return this.items();
    return this.items().filter((item) => {
      const attrs = this.searchAttributes();
      if (attrs.length > 0) {
        return attrs.some((attr) => String(item[attr as keyof T] ?? '').toLowerCase().includes(term));
      }
      return this.getLabel(item).toLowerCase().includes(term);
    });
  });

  readonly displayedItems = computed(() => {
    if (!this.limitItems()) return this.allFilteredItems();
    const limit = (this.currentPage() + 1) * this.pageSize();
    return this.allFilteredItems().slice(0, limit);
  });

  /** Selected items not present in the current filtered list.
   *  Rendered as hidden MatOptions so MatSelect can build the trigger label. */
  readonly hiddenSelectedItems = computed(() => {
    const visibleValues = new Set(this.displayedItems().map(item => this.getValue(item)));

    if (this.multiple()) {
      const selectedValues = this.internalValue();
      if (!Array.isArray(selectedValues) || selectedValues.length === 0) return [];
      return this.items().filter(item => {
        const v = this.getValue(item);
        return selectedValues.includes(v) && !visibleValues.has(v);
      });
    } else {
      const selectedValue = this.internalValue();
      if (selectedValue === null || selectedValue === undefined || selectedValue === '') return [];
      if (visibleValues.has(selectedValue)) return [];
      const matchingItem = this.items().find(item => this.getValue(item) === selectedValue);
      return matchingItem ? [matchingItem] : [];
    }
  });

  readonly remainingCount = computed(() => this.allFilteredItems().length - this.displayedItems().length);
  readonly hasMore = computed(() => this.remainingCount() > 0);

  readonly hasSelection = computed(() => {
    // In action-buttons mode, reflect the committed (applied) value
    const val = this.showActionButtons() ? this.appliedValue() : this.internalValue();
    if (this.multiple()) return Array.isArray(val) && val.length > 0;
    return val !== null && val !== undefined && val !== '';
  });

  readonly hasPendingSelection = computed(() => {
    const val = this.internalValue();
    if (this.multiple()) return Array.isArray(val) && val.length > 0;
    return val !== null && val !== undefined && val !== '';
  });

  onSelectionChange(event: any): void {
    this.internalValue.set(event.value);
    if (!this.showActionButtons()) {
      this.onChange(event.value);
      this.onTouched();
    }
    this.cdr.markForCheck();
  }

  applySelection(): void {
    const value = this.internalValue();
    this.appliedValue.set(value);
    this.onChange(value);
    this.onTouched();
    this.selectElement.close();
  }

  onPanelClose(): void {
    if (this.showActionButtons()) {
      // Revert pending checkmarks to the last applied value
      const committed = this.appliedValue();
      this.internalValue.set(committed ?? (this.multiple() ? [] : null));
      this.searchTerm.set('');
      this.cdr.markForCheck();
    }
  }

  clearAll(event?: Event): void {
    if (event) event.stopPropagation();

    const emptyValue = this.multiple() ? [] : null;

    this.internalValue.set(emptyValue);
    this.appliedValue.set(emptyValue);
    this.searchTerm.set('');

    if (this.ngControl?.control) {
      this.ngControl.control.setValue(emptyValue);
      this.ngControl.control.markAsDirty();
      this.ngControl.control.markAsTouched();
      this.ngControl.control.updateValueAndValidity();
    }

    this.onChange(emptyValue);
    this.onTouched();

    if (this.showActionButtons()) {
      this.selectElement?.close();
    }

    this.cdr.detectChanges();
  }

  onSearchInput(event: Event): void {
    const target = event.target as HTMLInputElement;
    let value = target.value;
    if (this.numericOnly()) {
      const filtered = value.replace(/\D/g, '');
      if (filtered !== value) {
        target.value = filtered;
        value = filtered;
      }
    }
    this.searchTerm.set(value);
    this.currentPage.set(0);
    this.searchChange.emit(value);
  }

  loadMore(event: Event): void {
    event.stopPropagation();
    this.currentPage.update(p => p + 1);
  }

}
