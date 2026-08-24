import {ChangeDetectionStrategy, Component, computed, DestroyRef, inject, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {MatTooltipModule} from '@angular/material/tooltip';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInput} from '@angular/material/input';
import {MatDatepickerToggle} from '@angular/material/datepicker';
import {FormControl, ReactiveFormsModule} from '@angular/forms';
import {takeUntilDestroyed, toSignal} from '@angular/core/rxjs-interop';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {finalize} from 'rxjs';

import {AppBreadcrumbComponent, BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../components/app-tittle/app-title.component';
import {AppTableComponent, TableColumn, TableData} from '../../components/app-table/app-table.component';
import {ActionButtons, CustomCell} from '../../components/app-table/app-table-directives';
import {NotificationService} from '../../services/notification-service';
import {InAppNotification, InAppNotificationApiService} from '../../services/in-app-notification.service';
import {GenericDropdownComponent} from '../../shared/filter/generic-dropdown/generic-dropdown';
import {FilterPeriod, PeriodData} from '../../shared/filter/filter-period/filter-period';
import {WhatsappFormatPipe} from '../../shared/pipes/whatsapp-format.pipe';

@Component({
  selector: 'app-notifications-listagem',
  standalone: true,
  imports: [
    CommonModule,
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppTableComponent,
    ActionButtons,
    CustomCell,
    MatIconModule,
    MatButtonModule,
    MatTooltipModule,
    MatFormFieldModule,
    MatInput,
    MatDatepickerToggle,
    ReactiveFormsModule,
    TranslatePipe,
    GenericDropdownComponent,
    FilterPeriod,
    WhatsappFormatPipe,
  ],
  templateUrl: './notifications-listagem.html',
  styleUrl: './notifications-listagem.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NotificationsListagem {
  private readonly apiService = inject(InAppNotificationApiService);
  private readonly toast = inject(NotificationService);
  private readonly translate = inject(TranslateService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly langChange = toSignal(this.translate.onLangChange, {initialValue: null});

  readonly isPt = computed(() => {
    this.langChange();
    return this.translate.getCurrentLang() === 'pt'
  });
  readonly breadcrumbs = computed<BreadcrumbItem[]>(() => {
    this.langChange();
    return [
      {label: 'Change Over Control'},
      {label: this.translate.instant('notifications.title')},
    ];
  });

  readonly isLoading = signal(false);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(10);
  readonly totalElements = signal(0);
  private readonly items = signal<InAppNotification[]>([]);

  // Period filter
  readonly activeDate = signal(false);
  readonly selectedPeriodData = signal<PeriodData>({});
  private documentClickListener: EventListener | null = null;

  // Status filter — null means "all" (no selection = show all)
  readonly statusControl = new FormControl<string | null>(null);

  readonly statusOptions = computed<{value: string; label: string}[]>(() => {
    this.langChange();
    return [
      {value: 'READ', label: this.translate.instant('notifications.filters.read')},
      {value: 'UNREAD', label: this.translate.instant('notifications.filters.unread')},
    ];
  });

  readonly hasActiveDateFilter = computed(() =>
    !!(this.selectedPeriodData().startDate || this.selectedPeriodData().endDate)
  );

  readonly inputDateForm = computed(() => {
    const data = this.selectedPeriodData();
    const start = this.formatDateDisplay(data.startDate);
    const end = this.formatDateDisplay(data.endDate);
    return start && end ? `${start}  |  ${end}` : '';
  });

  readonly columns = computed<TableColumn[]>(() => {
    this.langChange();
    return [
      {key: 'message', label: this.translate.instant('notifications.columns.description'), type: 'text'},
      {key: 'moduleLabel', label: this.translate.instant('notifications.columns.module'), type: 'text'},
      {key: 'createdAt', label: this.translate.instant('notifications.columns.date'), type: 'date-time'},
      {key: 'statusLabel', label: this.translate.instant('notifications.columns.status'), type: 'text'},
      {key: 'actions', label: this.translate.instant('notifications.columns.actions'), type: 'action'},
    ];
  });

  readonly tableData = computed<TableData[]>(() => {
    this.langChange();
    return this.items().map(n => ({
      ...n,
      moduleLabel: this.resolveModuleLabel(n.contextType),
      statusLabel: n.readAt
        ? this.translate.instant('notifications.status.read')
        : this.translate.instant('notifications.status.unread'),
    }));
  });

  constructor() {
    this.apiService.notificationsChanged$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.load());

    this.statusControl.valueChanges.pipe(
      takeUntilDestroyed(this.destroyRef),
    ).subscribe(() => {
      this.pageIndex.set(0);
      this.load();
    });
    this.load();
  }

  private load(): void {
    this.isLoading.set(true);
    const status = this.statusControl.value ?? 'ALL';
    const startDate = this.formatDateForBackend(this.selectedPeriodData().startDate);
    const endDate = this.formatDateForBackend(this.selectedPeriodData().endDate);

    this.apiService.getAll(this.pageIndex(), this.pageSize(), status, startDate, endDate)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.isLoading.set(false)),
      )
      .subscribe({
        next: page => {
          this.items.set(page.content);
          this.totalElements.set(page.totalElements);
        },
        error: () => {
          this.toast.showError(this.translate.instant('notifications.loadError'));
        },
      });
  }

  onPageChange(e: any): void {
    this.pageIndex.set(e.pageIndex);
    this.pageSize.set(e.pageSize);
    this.load();
  }

  handleApplyFilters(period?: PeriodData): void {
    this.selectedPeriodData.set(period ?? {});
    this.pageIndex.set(0);
    this.closeDropdown();
    this.load();
  }

  onClearDates(): void {
    this.selectedPeriodData.set({});
    this.pageIndex.set(0);
    this.closeDropdown();
    this.load();
  }

  toggleDropdown(event: MouseEvent): void {
    event.stopPropagation();
    const target = event.target as HTMLElement;
    if (target.classList.contains('clear-icon')) return;
    if (target.tagName.toLowerCase() === 'mat-label') return;
    this.activeDate.update(v => {
      if (!v) this.addDocumentClickListener();
      else this.removeDocumentClickListener();
      return !v;
    });
  }

  markAsRead(row: any): void {
    if (row['readAt']) return;
    this.apiService.markAsRead(row['recipientId'])
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.items.update(list =>
            list.map(n => n.recipientId === row['recipientId']
              ? {...n, readAt: new Date().toISOString()}
              : n
            )
          );
        },
        error: () => this.toast.showError(this.translate.instant('notifications.markReadError')),
      });
  }

  // markAsUnread(row: any): void {
  //   if (!row['readAt']) return;
  //   this.apiService.markAsUnread(row['recipientId'])
  //     .pipe(takeUntilDestroyed(this.destroyRef))
  //     .subscribe({
  //       next: () => {
  //         this.items.update(list =>
  //           list.map(n => n.recipientId === row['recipientId']
  //             ? {...n, readAt: null}
  //             : n
  //           )
  //         );
  //       },
  //       error: () => this.toast.showError(this.translate.instant('notifications.markUnreadError')),
  //     });
  // }

  private resolveModuleLabel(contextType: string): string {
    const t = (key: string) => this.translate.instant(key);
    if (contextType === 'CHECKLIST') return `${t('sidenav.checklist')} ${t('sidenav.checklistManagement')}`;
    if (contextType === 'CHECKLIST_OPERATION') return `${t('sidenav.checklist')} ${t('sidenav.operator')}`;
    const keyMap: Record<string, string> = {
      WO: 'sidenav.planningPrioritization',
      BOM: 'sidenav.products',
      FEEDER_LIST: 'sidenav.feederList',
      WF: 'sidenav.wf',
      ASSEMBLY: 'sidenav.assembly',
      AUTO_SCALE: 'sidenav.autoEscalation',
      APPROVAL_FLOW: 'sidenav.approvalFlow',
      ABSENCE_SIGNAL: 'titles.sinalAbsence',
    };
    const key = keyMap[contextType];
    return key ? t(key) : contextType;
  }

  private formatDateForBackend(date: Date | null | undefined): string | undefined {
    if (!date) return undefined;
    const d = new Date(date);
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  private formatDateDisplay(date: Date | null | undefined): string {
    if (!date) return '';
    return new Date(date).toLocaleDateString('pt-BR');
  }

  private closeDropdown(): void {
    this.activeDate.set(false);
    this.removeDocumentClickListener();
  }

  private addDocumentClickListener(): void {
    this.removeDocumentClickListener();
    const listener: EventListener = (event: Event) => {
      const clickedEl = event.target as HTMLElement;
      const panel = document.querySelector('.notifications-period');
      if (panel && !panel.contains(clickedEl) && !this.isDatePickerClick(clickedEl)) {
        this.closeDropdown();
      }
    };
    this.documentClickListener = listener;
    document.addEventListener('click', listener);
  }

  private isDatePickerClick(element: HTMLElement): boolean {
    const excluded = [
      'mat-calendar', 'mat-calendar-body', 'mat-calendar-body-cell',
      'mat-datepicker-content', 'cdk-overlay-container', 'mat-dialog-container',
    ];
    return excluded.some(cls =>
      element.classList?.contains(cls) || element.closest(`.${cls}`) !== null
    );
  }

  private removeDocumentClickListener(): void {
    if (this.documentClickListener) {
      document.removeEventListener('click', this.documentClickListener);
      this.documentClickListener = null;
    }
  }
}
