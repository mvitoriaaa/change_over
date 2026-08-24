import {Component, computed, effect, ElementRef, input, output, signal, ViewChild, WritableSignal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {MatIconModule} from '@angular/material/icon';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatSelect, MatSelectModule} from '@angular/material/select';
import {MatOptionModule} from '@angular/material/core';
import {TranslatePipe} from '@ngx-translate/core';

/**
 * The component is a sophisticated multi-select filter component that provides part number
 * selection functionality with autocomplete search capabilities. It combines Angular Material's
 * select component with custom search functionality and pagination to handle large datasets efficiently.
 * `FilterPartNumber`
 */

@Component({
  selector: 'app-filter-part-number',
  imports: [
    MatIconModule,
    FormsModule,
    MatFormFieldModule,
    MatSelectModule,
    MatOptionModule,
    TranslatePipe,
  ],
  standalone: true,
  templateUrl: './filter-part-number.html',
  styleUrl: './filter-part-number.scss'
})

export class FilterPartNumberComponent {
  @ViewChild('searchInput') searchInput!: ElementRef<HTMLInputElement>;
  @ViewChild('partNumberSelect') partNumberSelect!: MatSelect;
  Array = Array
  placeholder = input('Part Number');
  searchChange = output<string>();

  searchTerm = signal('');

  private readonly pageSize = signal(5);
  private readonly currentPage = signal(0);
  isButtonActive = input(false);
  clearButtonDisabled = input(true);

  /**
   * Complete list of available part numbers for selection
   */
  readonly allPartNumber = input<string[]>([]);
  /**
   * Previously selected part numbers to restore/persist from previous session or filter state
   */
  readonly selectedPartNumbers = input<string[]>([]);
  /**
   * Emits the current selection whenever part numbers are selected/deselected
   */
  readonly selectedPartNumbersOutput = output<string[]>();
  readonly applyFilters = output<string[]>();
  protected showSelecions: WritableSignal<boolean> = signal(false);

  readonly displayValue = computed(() => {
    const selected = Array.from(this.selectedPartNumbersSet);

    if (selected.length === 0) {
      return '';
    }
    return selected.join(', ');
  });

  readonly clearFilter = output<void>();

  readonly searchFilter = signal('');
  selectedPartNumbersSet = new Set<string>();

  isFilterActive = signal(false);

  toggleFilter(event: Event): void {
    event.stopPropagation();
    this.isFilterActive.update(value => !value);
  }



  constructor() {
    effect(() => {
      const inputValues = this.selectedPartNumbers();
      this.selectedPartNumbersSet.clear();
      inputValues.forEach(pn => this.selectedPartNumbersSet.add(pn));
    });
  }

  private readonly allFilteredPns = computed(() => {
    const searchTerm = this.searchFilter().toLowerCase();
    const availablePartNumbers = this.allPartNumber();

    return searchTerm
      ? availablePartNumbers.filter(partNumber =>
        partNumber.toLowerCase().includes(searchTerm)
      )
      : availablePartNumbers;
  });

  readonly filteredPns = computed(() => {
    const filtered = this.allFilteredPns();
    const endIndex = (this.currentPage() + 1) * this.pageSize();
    return filtered.slice(0, endIndex);
  });
  readonly remainingItemsCount = computed(() => {
    return this.allFilteredPns().length - this.filteredPns().length;
  });

  readonly hasMoreItems = computed(() => {
    return this.allFilteredPns().length > this.filteredPns().length;
  });

  onSelectionChange(event: any): void {
    const selectedValues = event.value as string[];
    this.selectedPartNumbersSet.clear();
    selectedValues.forEach(pn => this.selectedPartNumbersSet.add(pn));
    this.emitSelectedValues();
  }

  private emitSelectedValues(): void {
    const selected = Array.from(this.selectedPartNumbersSet);
    this.selectedPartNumbersOutput.emit(selected);
  }

  onSearchInput(event: Event): void {
    const target = event.target as HTMLInputElement;
    if (!target) return;
    this.searchFilter.set(target.value);
    this.currentPage.set(0);
  }

  hasSelectedItems(): boolean {
    return this.selectedPartNumbersSet.size > 0;
  }

  protected onApplyFilters() {
    const selectedPartNumbers = Array.from(this.selectedPartNumbersSet);
    this.applyFilters.emit(selectedPartNumbers);
    this.showSelecions.set(true);
  }

  clearAll(event?: Event): void {
    if (event) {
      event.stopPropagation();
    }

    this.selectedPartNumbersSet.clear();
    this.searchFilter.set('');
    this.emitSelectedValues();
    this.clearFilter.emit();
    this.showSelecions.set(false);

  }
}
