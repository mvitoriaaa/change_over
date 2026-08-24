import {ChangeDetectionStrategy, Component, computed, DestroyRef, effect, inject, signal} from '@angular/core';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {switchMap} from 'rxjs/operators';
import {TranslatePipe} from '@ngx-translate/core';
import {
  ChangeoverData,
  DashboardFilterOptions,
  DashboardPeriod,
  DashboardService
} from '../../../../services/dashboard.service';
import {DashboardFilters, DashboardFilterState} from '../../dashboard-filters/dashboard-filters';
import {DashboardChangeoverCards} from '../dashboard-changeover-cards/dashboard-changeover-cards';
import {DashboardChangeoverCharts} from '../dashboard-changeover-charts/dashboard-changeover-charts';
import {DashboardChangeoverHistory} from '../dashboard-changeover-history/dashboard-changeover-history';
import {AppPanelTitle} from '../../../../shared/components/app-panel-title/app-panel-title';

@Component({
  selector: 'app-dashboard-changeover-home',
  standalone: true,
  imports: [
    DashboardFilters,
    DashboardChangeoverCards,
    DashboardChangeoverCharts,
    DashboardChangeoverHistory,
    AppPanelTitle,
    TranslatePipe,
  ],
  templateUrl: './dashboard-changeover-home.html',
  styleUrl: './dashboard-changeover-home.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DashboardChangeoverHome {
  private readonly dashboardService = inject(DashboardService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly refreshTick = signal(0);

  private readonly _filterOptions = toSignal(
    toObservable(this.refreshTick).pipe(
      switchMap(() => this.dashboardService.getFilterOptions())
    ),
    {initialValue: {smtLines: [], partNumbers: []} as DashboardFilterOptions}
  );

  protected readonly smtLineFilterOptions = computed(() => this._filterOptions()?.smtLines ?? []);
  protected readonly partNumberFilterOptions = computed(() => this._filterOptions()?.partNumbers ?? []);

  protected readonly period = signal<DashboardPeriod>('6m');
  protected readonly smtLines = signal<string[]>([]);
  protected readonly partNumbers = signal<string[]>([]);

  protected readonly isLoading = signal(false);
  protected readonly data = signal<ChangeoverData | null>(null);
  protected readonly lastUpdated = signal<Date | null>(null);

  constructor() {
    const interval = setInterval(() => {
      this.refreshTick.update(v => v + 1);
    }, 5 * 60 * 1000);
    this.destroyRef.onDestroy(() => clearInterval(interval));

    effect((onCleanup) => {
      const period = this.period();
      const smtLines = this.smtLines();
      const partNumbers = this.partNumbers();
      const _tick = this.refreshTick();

      this.isLoading.set(true);
      const sub = this.dashboardService.getChangeoverData(period, smtLines, partNumbers).subscribe({
        next: d => {
          this.data.set(d);
          this.lastUpdated.set(new Date());
          this.isLoading.set(false);
        },
        error: () => this.isLoading.set(false),
      });

      onCleanup(() => sub.unsubscribe());
    });
  }

  protected manualRefresh(): void {
    this.refreshTick.update(v => v + 1);
  }

  protected onFiltersChange(state: DashboardFilterState): void {
    this.period.set(state.period);
    this.smtLines.set(state.smtLines);
    this.partNumbers.set(state.partNumbers);
  }
}
