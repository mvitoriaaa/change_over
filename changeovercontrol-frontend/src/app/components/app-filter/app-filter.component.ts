import {Component, EventEmitter, Input, Output} from '@angular/core';
import {MatSelectModule} from '@angular/material/select';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatIconModule} from '@angular/material/icon';
import {FormsModule} from '@angular/forms';
import {CommonModule} from '@angular/common';

export interface FilterOption {
  value: string;
  label: string;
}

@Component({
  selector: 'app-filter',
  standalone: true,
  imports: [
    MatSelectModule,
    MatFormFieldModule,
    MatIconModule,
    FormsModule,
    CommonModule
  ],
  templateUrl: './app-filter.component.html',
  styleUrls: ['./app-filter.component.scss']
})
export class AppFilterComponent {
  @Input() label = 'Status';
  @Input() placeholder = 'Todos';
  @Input() options: FilterOption[] = [
    { value: 'todos', label: 'Todos' },
    { value: 'ativo', label: 'Ativo' },
    { value: 'inativo', label: 'Inativo' }
  ];
  @Input() selectedValue = 'todos';
  @Output() filterChange = new EventEmitter<string>();

  onSelectionChange(value: string): void {
    this.selectedValue = value;
    this.filterChange.emit(value);
  }
}
