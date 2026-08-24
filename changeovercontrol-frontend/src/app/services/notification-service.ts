import {Injectable, signal} from '@angular/core';

export interface ToastItem {
  id: number;
  message: string;
  type: 'success' | 'error' | 'warning' | 'info';
}

@Injectable({
  providedIn: 'root'
})
export class NotificationService {
  private counter = 0;
  readonly toasts = signal<ToastItem[]>([]);

  private readonly MAX_TOASTS = 2;

  private add(message: string, type: ToastItem['type'], duration = 5000): void {
    const id = ++this.counter;
    this.toasts.update(list => {
      const updated = [...list, { id, message, type }];
      return updated.length > this.MAX_TOASTS ? updated.slice(-this.MAX_TOASTS) : updated;
    });
    setTimeout(() => this.dismiss(id), duration);
  }

  dismiss(id: number): void {
    this.toasts.update(list => list.filter(t => t.id !== id));
  }

  showSuccess(message: string, duration?: number): void { this.add(message, 'success', duration); }
  showError(message: string, duration?: number): void { this.add(message, 'error', duration); }
  showWarning(message: string, duration?: number): void { this.add(message, 'warning', duration); }
  showInfo(message: string, duration?: number): void { this.add(message, 'info', duration); }
}
