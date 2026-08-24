import {ChangeDetectionStrategy, Component, computed, inject, input} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';
import {MatProgressSpinner} from '@angular/material/progress-spinner';
import {DashboardHistoryEntry} from '../../../../services/dashboard.service';
import {AppStatusToastComponent} from '../../../../components/app-status-toast/app-status-toast.component';
import {Status} from '../../../../shared/enums/status';
import {AppPanelTitle} from '../../../../shared/components/app-panel-title/app-panel-title';
import {LangService} from '../../../../services/lang-service';
import {ReactiveDatePipe} from '../../../../shared/pipes/reactive-date-pipe';
import {MinutesToTimePipe} from '../../../../shared/pipes/minutes-to-time-pipe';

@Component({
  selector: 'app-dashboard-changeover-history',
  standalone: true,
  imports: [TranslatePipe, MatProgressSpinner, AppStatusToastComponent, AppPanelTitle, ReactiveDatePipe, MinutesToTimePipe],
  templateUrl: './dashboard-changeover-history.html',
  styleUrl: './dashboard-changeover-history.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DashboardChangeoverHistory {
  entries = input<DashboardHistoryEntry[]>([]);
  isLoading = input<boolean>(false);

  private lang = inject(LangService);

  protected readonly Status = Status;

  protected readonly dateTimeFormat = computed(() =>
    this.lang.currentLanguage() === 'pt'
      ? "dd/MM/yyyy 'às' HH'h'mm'"
      : "MM/dd/yyyy 'at' HH:mm"
  );

  protected readonly dateTimeFormatShort = computed(() =>
    this.lang.currentLanguage() === 'pt'
      ? "dd/MM 'às' HH'h'mm'"
      : "MM/dd 'at' HH:mm"
  );

  protected readonly locale = computed(() => this.lang.locale());

  protected delayTime(entry: DashboardHistoryEntry): number | undefined {
    return entry.delayMinutes != null && entry.delayMinutes > 0 ? entry.delayMinutes : undefined;
  }
}
