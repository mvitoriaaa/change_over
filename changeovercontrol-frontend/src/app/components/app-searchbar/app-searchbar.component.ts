import {Component, input, InputSignal, model, output} from '@angular/core';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatIconModule} from '@angular/material/icon';
import {MatInputModule} from '@angular/material/input';
import {FormsModule} from '@angular/forms';
import {CommonModule} from '@angular/common';

@Component({
  selector: 'app-searchbar',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule
  ],
  templateUrl: './app-searchbar.component.html',
  styleUrls: ['./app-searchbar.component.scss']
})
export class AppSearchbarComponent {
  placeholder = input('Pesquisar');
  searchChange = output<string>();
  disabled: InputSignal<boolean> = input(false);

  searchTerm = model('');

  onInputChange(newValue: string): void {
    this.searchTerm.set(newValue);
    this.searchChange.emit(newValue);
  }

  clearSearch(): void {
    this.onInputChange('');
  }
}
