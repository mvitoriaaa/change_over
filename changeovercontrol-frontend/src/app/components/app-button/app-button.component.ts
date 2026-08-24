import {CommonModule} from '@angular/common';
import {Component, EventEmitter, input, Output} from '@angular/core';
import {MatIconModule} from '@angular/material/icon';

@Component({
  selector: 'app-button',
  standalone: true,
  imports: [CommonModule, MatIconModule],
  templateUrl: './app-button.component.html',
  styleUrl: './app-button.component.scss'
})
export class AppButtonComponent {
  text = input('Button');
  icon = input('');
  value = input<any>(null);
  type = input<'button' | 'submit' | 'reset'>('button');
  variant = input<'primary' | 'outline' | 'filter' | 'cancel'>('primary');
  class = input('');
  disabled = input(false);

  isActive = input<boolean>(false);
  isEngaged = input<boolean>(false);

  @Output() clicked = new EventEmitter<any>();


  handleClick(): void {
    if (!this.disabled()) {
      this.clicked.emit(this.value());
    }
  }
}
