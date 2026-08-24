import {Component, inject} from '@angular/core';
import {NotificationService} from '../../../services/notification-service';
import {AppToastComponent} from './app-toast';

@Component({
  selector: 'app-toast-container',
  standalone: true,
  imports: [AppToastComponent],
  template: `
    <div class="toast-container">
      @for (toast of notificationService.toasts(); track toast.id) {
        <app-toast [toast]="toast" (dismiss)="notificationService.dismiss($event)" />
      }
    </div>
  `,
  styles: [`
    .toast-container {
      position: fixed;
      top: 16px;
      right: 16px;
      z-index: 10001;
      display: flex;
      flex-direction: column;
      gap: 8px;
      pointer-events: none;
    }
    .toast-container app-toast {
      pointer-events: all;
    }
  `],
})
export class AppToastContainerComponent {
  protected readonly notificationService = inject(NotificationService);
}
