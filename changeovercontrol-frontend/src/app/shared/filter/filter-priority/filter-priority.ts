import {Component, computed, effect, inject, input, output, signal} from '@angular/core';
import {MatButtonToggle, MatButtonToggleChange, MatButtonToggleGroup} from '@angular/material/button-toggle';
import {TranslateService} from '@ngx-translate/core';
import {LangService} from '../../../services/lang-service';

@Component({
  selector: 'app-filter-priority',
  imports: [
    MatButtonToggleGroup,
    MatButtonToggle
  ],
  template: `
    <section class="priority-toggle-group-container">
      <mat-button-toggle-group
        name="priority"
        aria-label="priority"
        [hideMultipleSelectionIndicator]="hideMultipleSelectionIndicator()"
        multiple
        [value]="getGroupValues()"
        (change)="onSelectionChange($event)"
      >
        @for (priority of priorityOptions().slice(0, -1); track priority) {
          <mat-button-toggle
            [value]="getPriorityValue(priority)"
          >{{ priority }}
          </mat-button-toggle>
        }
      </mat-button-toggle-group>
      <mat-button-toggle
        class="no-priority-toggle"
        [checked]="isNoPrioritySelected()"
        [value]="0"
        (change)="onNoPriorityChange($event)"
        [attr.aria-label]="noPriorityLabel()">
        {{ noPriorityLabel() }}
      </mat-button-toggle>
    </section>

  `,
  standalone: true,
  styleUrl: './filter-priority.scss'
})

export class FilterPriority {
  private translate = inject(TranslateService);
  private langService = inject(LangService);

  hideMultipleSelectionIndicator = signal(true);
  priorityOptions = input<string[]>([]);
  selectedPriorities = input<number[]>([]);

  selectedPrioritiesOutput = output<number[]>();
  selectedValues: number[] = [];
  noPriorityLabel = computed(() => {
    this.langService.currentLanguage(); // Para reagir a mudanças de idioma
    return this.translate.instant('filters.priority.noPriority');
  });

  getPriorityValue(priority: string): number {
    return parseInt(priority.trim(), 10);
  }
  getGroupValues(): number[] {
    return this.selectedValues.filter(v => v !== 0);
  }
  isNoPrioritySelected(): boolean {
    return this.selectedValues.includes(0);
  }

  constructor() {

    effect(() => {
      const inputValues = this.selectedPriorities();
      this.selectedValues = [...inputValues];
    });
  }

  onSelectionChange(event: MatButtonToggleChange) {
    const groupValues = event.value || [];
    const noPrioritySelected = this.selectedValues.includes(0);

    this.selectedValues = [...groupValues];

    if (noPrioritySelected) {
      this.selectedValues.push(0);
    }

    this.emitSelectedValues();
  }


  onNoPriorityChange(event: MatButtonToggleChange) {
    const noPriorityValue = 0;

    if (event.source.checked) {
      if (!this.selectedValues.includes(noPriorityValue)) {
        this.selectedValues.push(noPriorityValue);
      }
    } else {
      this.selectedValues = this.selectedValues.filter(value => value !== noPriorityValue);
    }
    this.emitSelectedValues();
  }

  private emitSelectedValues() {
    this.selectedPrioritiesOutput.emit([...this.selectedValues]);
  }
}
