import {Component, input, output} from '@angular/core';
import {NgClass} from '@angular/common';
import {MatIcon} from '@angular/material/icon';
import {ToastItem} from '../../../services/notification-service';

@Component({
  selector: 'app-toast',
  standalone: true,
  imports: [NgClass, MatIcon],
  templateUrl: './app-toast.html',
  styleUrl: './app-toast.scss'
})
export class AppToastComponent {
  toast = input.required<ToastItem>();
  dismiss = output<number>();

  getIcon(): string {
    const icons: Record<string, string> = {
      success: 'check_circle',
      error: 'error',
      warning: 'warning',
      info: 'info'
    };
    return icons[this.toast().type];
  }
}
