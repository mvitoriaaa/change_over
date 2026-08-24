import {ChangeDetectionStrategy, Component, computed, input} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';
import {DashboardCard} from '../../dashboard-card/dashboard-card';
import {DashboardSummary} from '../../../../services/dashboard.service';

interface KpiCard {
  titleKey: string;
  value: string;
  iconName: string;
  accentColor: string;
}

@Component({
  selector: 'app-dashboard-changeover-cards',
  standalone: true,
  imports: [DashboardCard, TranslatePipe],
  templateUrl: './dashboard-changeover-cards.html',
  styleUrl: './dashboard-changeover-cards.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DashboardChangeoverCards {
  summary = input<DashboardSummary | null>(null);
  isLoading = input<boolean>(false);

  protected readonly cards = computed<KpiCard[]>(() => {
    const s = this.summary();
    return [
      {
        titleKey: 'dashboard.cards.incoming',
        value: s != null ? String(s.incomingCount) : '—',
        iconName: 'schedule',
        accentColor: '#6c757d',
      },
      {
        titleKey: 'dashboard.cards.inProgress',
        value: s != null ? String(s.inProgressCount) : '—',
        iconName: 'sync',
        accentColor: '#0077ff',
      },
      {
        titleKey: 'dashboard.cards.completed',
        value: s != null ? String(s.completedCount) : '—',
        iconName: 'check_circle',
        accentColor: '#43A047',
      },
      {
        titleKey: 'dashboard.cards.avgTime',
        value: s != null ? `${s.avgCompletionMinutes} min` : '—',
        iconName: 'timer',
        accentColor: '#F9A825',
      },
    ];
  });
}
