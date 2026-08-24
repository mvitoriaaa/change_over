import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  effect,
  ElementRef,
  EventEmitter,
  HostListener,
  inject,
  OnInit,
  Output,
  signal
} from '@angular/core';
import {takeUntilDestroyed, toSignal} from '@angular/core/rxjs-interop';
import {DatePipe, NgClass} from '@angular/common';
import {RouterLink} from '@angular/router';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {MatTooltipModule} from '@angular/material/tooltip';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {WhatsappFormatPipe} from '../../shared/pipes/whatsapp-format.pipe';
import {InAppNotification, InAppNotificationApiService} from '../../services/in-app-notification.service';
import {WebsocketService} from '../../shared/websocket/services/websocket.service';
import {WebsocketTopics} from '../../shared/websocket/enums/websocket-topics';
import {PushPayload} from '../../shared/websocket/interfaces/websocket-messages';


@Component({
  selector: 'app-notification-bell',
  standalone: true,
  imports: [RouterLink, MatIconModule, MatButtonModule, MatTooltipModule, TranslatePipe, DatePipe, NgClass, WhatsappFormatPipe],
  templateUrl: './notification-bell.html',
  styleUrl: './notification-bell.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NotificationBell implements OnInit {


  @Output() panelOpened = new EventEmitter<void>();
  private readonly apiService = inject(InAppNotificationApiService);
  private readonly wsService = inject(WebsocketService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly translate = inject(TranslateService);
  private readonly elRef = inject(ElementRef);
  private readonly langChange = toSignal(this.translate.onLangChange, {initialValue: null});
  readonly isPt = computed(() => {
    this.langChange();
    return this.translate.getCurrentLang() === 'pt'
  });

  protected readonly isOpen = signal(false);
  protected readonly panelTop = signal(0);
  protected readonly panelRight = signal(0);
  protected readonly unreadCount = signal(0);
  protected readonly notifications = signal<InAppNotification[]>([]);
  protected readonly isLoading = signal(false);

  protected readonly badgeLabel = computed(() => {
    const n = this.unreadCount();
    if (n === 0) return '';
    return n > 9 ? '+9' : String(n);
  });

  protected readonly dateFormat = computed(() => {
    this.langChange();
    return this.translate.getCurrentLang() === 'en' ? 'MM/dd/yyyy - HH:mm' : 'dd/MM/yyyy - HH:mm';
  });

  constructor() {
    effect(() => {
      if (this.isOpen()) this.loadRecent();
    });
  }

  ngOnInit(): void {
    this.loadCount();
    this.apiService.notificationsChanged$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.loadCount();
        if (this.isOpen()) this.loadRecent();
      });

    this.wsService
      .getTopicObservable(WebsocketTopics.USER_NOTIFICATIONS)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((payload: PushPayload) => {
        this.unreadCount.update(c => c + 1);
        if (this.isOpen()) {
          this.notifications.update(list => [this.pushToNotification(payload), ...list].slice(0, 5));
        }
      });
  }

  togglePanel(event: Event): void {
    event.stopPropagation();

    if (!this.isOpen()) {
      const rect = (this.elRef.nativeElement as HTMLElement).getBoundingClientRect();

      this.panelTop.set(rect.bottom + 4);
      this.panelRight.set(window.innerWidth - rect.right);

      this.panelOpened.emit();
    }

    this.isOpen.update(v => !v);
  }

  @HostListener('document:click')
  onDocumentClick(): void {
    if (this.isOpen()) this.isOpen.set(false);
  }

  onPanelClick(event: Event): void {
    event.stopPropagation();
  }

  markAsRead(n: InAppNotification, event: Event): void {
    event.stopPropagation();
    if (n.readAt) return;
    this.apiService.markAsRead(n.recipientId).subscribe({
      next: () => {
        this.notifications.update(list =>
          list.map(item => item.recipientId === n.recipientId ? {...item, readAt: new Date().toISOString()} : item)
        );
      },
    });
  }

  markAllAsRead(event: Event): void {
    event.stopPropagation();
    this.apiService.markAllAsRead().subscribe({
      next: () => {
        this.notifications.update(list => list.map(n => ({...n, readAt: n.readAt ?? new Date().toISOString()})));
      },
    });
  }

  private loadCount(): void {
    this.apiService.getUnreadCount().subscribe({
      next: count => this.unreadCount.set(count),
      error: () => {},
    });
  }

  private loadRecent(): void {
    this.isLoading.set(true);
    this.apiService.getRecentUnread().subscribe({
      next: items => {
        this.notifications.set(items);
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false),
    });
  }

  private pushToNotification(p: PushPayload): InAppNotification {
    return {
      recipientId: p.recipientId,
      notificationId: 0,
      contextType: p.contextType,
      contextId: p.contextId,
      subject: p.subject,
      message: p.message,
      subjectEn: p.subject,
      messageEn: p.message,
      readAt: null,
      createdAt: p.createdAt,
    };
  }
}
