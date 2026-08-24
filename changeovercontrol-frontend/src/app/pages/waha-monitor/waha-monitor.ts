import {ChangeDetectionStrategy, Component, computed, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {CommonModule, DatePipe} from '@angular/common';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {MatTooltipModule} from '@angular/material/tooltip';
import {MatPaginatorModule, PageEvent} from '@angular/material/paginator';
import {MatDialog} from '@angular/material/dialog';
import {NgxEchartsDirective} from 'ngx-echarts';
import {EChartsOption} from 'echarts';

import {AppBreadcrumbComponent, BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../components/app-tittle/app-title.component';
import {AuthService} from '../../services/auth.service';
import {NotificationService} from '../../services/notification-service';
import {
  WahaAlertLog,
  WahaAlertQueue,
  WahaHealthStatus,
  WahaHourlyStat,
  WahaMonitorService,
  WahaMonitorStats
} from '../../services/waha-monitor.service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {WahaMonitorDetailDialog} from './detail-dialog/waha-monitor-detail-dialog';

@Component({
  selector: 'app-waha-monitor',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    AppBreadcrumbComponent,
    AppTitleComponent,
    MatIconModule,
    MatButtonModule,
    MatTooltipModule,
    MatPaginatorModule,
    NgxEchartsDirective,
    TranslatePipe,
  ],
  templateUrl: './waha-monitor.html',
  styleUrl: './waha-monitor.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WahaMonitorComponent implements OnDestroy, OnInit {
  private readonly service = inject(WahaMonitorService);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(NotificationService);
  private readonly dialog = inject(MatDialog);
  private readonly _translate: TranslateService = inject(TranslateService);
  private readonly _langChange = toSignal(this._translate.onLangChange);
  private eventSource: EventSource | null = null;

  private t(key: string, params?: object): string {
    return this._translate.instant(key, params);
  }

  readonly breadcrumbs = signal<BreadcrumbItem[]>([{label: 'Monitor'}, {label: 'Monitor WAHA'}]);

  stats = signal<WahaMonitorStats | null>(null);
  healthStatus = signal<WahaHealthStatus | null>(null);
  logs = signal<WahaAlertLog[]>([]);
  queue = signal<WahaAlertQueue[]>([]);
  hourlyStats = signal<WahaHourlyStat[]>([]);
  isLoading = signal(false);

  activeTab = signal<'historico' | 'pendentes'>('historico');
  currentPage = signal(0);
  totalPages = signal(0);
  totalElements = signal(0);
  pageSize = 20;

  // ── Status computeds ──────────────────────────────────────

  readonly sendingStatusActive = computed(() => {
    const s = this.stats();
    if (!s) return true;
    return !s.circuitBreakerOpen && !s.dailyLimitReached;
  });

  readonly wahaStatusUnknown = computed(() => {
    const h = this.healthStatus();
    return h != null && !h.healthCheckEnabled;
  });

  readonly wahaAvailable = computed(() => {
    const h = this.healthStatus();
    if (!h) return true;
    if (!h.healthCheckEnabled) return true;
    return !h.down;
  });

  readonly wahaUnavailableSince = computed(() => {
    const h = this.healthStatus();
    if (!h?.downSince) return null;
    return new Date(h.downSince).toLocaleString('pt-BR', {
      day: '2-digit', month: '2-digit', year: 'numeric',
      hour: '2-digit', minute: '2-digit',
    });
  });

  readonly overallStatusActive = computed(() => this.sendingStatusActive());

  // ── Daily progress ────────────────────────────────────────

  readonly dailyPercent = computed(() => {
    const s = this.stats();
    if (!s || !s.suspensionThreshold) return 0;
    return Math.min(100, Math.round((s.dailySentCount / s.suspensionThreshold) * 100));
  });

  readonly dailyBarClass = computed(() => {
    const p = this.dailyPercent();
    if (p >= 100) return 'bar-danger';
    if (p >= 80) return 'bar-warning';
    return 'bar-success';
  });

  // ── Countdown (remaining suspension time) ────────────────

  private cbTickInterval: ReturnType<typeof setInterval> | null = null;
  private statsRefreshInterval: ReturnType<typeof setInterval> | null = null;
  cbNow = signal(Date.now());

  readonly cbRemainingLabel = computed(() => {
    const s = this.stats();
    if (!s?.circuitBreakerOpen || !s.circuitBreakerOpenedAt) return null;
    const opened = new Date(s.circuitBreakerOpenedAt).getTime();
    const suspendUntil = opened + 60 * 60 * 1000;
    const remainMs = Math.max(0, suspendUntil - this.cbNow());
    const totalSec = Math.floor(remainMs / 1000);
    const hrs = Math.floor(totalSec / 3600).toString().padStart(2, '0');
    const min = Math.floor((totalSec % 3600) / 60).toString().padStart(2, '0');
    const sec = (totalSec % 60).toString().padStart(2, '0');
    return `${hrs}:${min}:${sec}`;
  });

  // ── Chart ─────────────────────────────────────────────────

  readonly chartOption = computed<EChartsOption>(() => {
    this._langChange();
    const data = this.hourlyStats();
    const maxHour = this.stats()?.maxPerHour ?? null;

    const maxDataVal = data.reduce((m, d) => Math.max(m, d.count), 0);
    const topVal = maxHour != null ? Math.max(maxDataVal, maxHour) : maxDataVal;
    const yMax = topVal <= 0 ? 5 : topVal + 1;

    const series: any[] = [
      {
        name: this.t('wahaMonitor.chart.seriesSent'),
        type: 'line',
        data: data.map(d => d.count),
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: {color: '#1a73e8', width: 2},
        itemStyle: {color: '#1a73e8'},
        areaStyle: {color: 'rgba(26, 115, 232, 0.08)'},
        ...(maxHour != null ? {
          markLine: {
            silent: true,
            symbol: 'none',
            data: [{yAxis: maxHour}],
            lineStyle: {color: '#e53935', type: 'solid', width: 1.5},
            label: {show: false},
          },
        } : {}),
      },
    ];

    if (maxHour != null) {
      series.push({
        name: this.t('wahaMonitor.chart.seriesLimit'),
        type: 'line',
        data: [],
        lineStyle: {color: '#e53935', type: 'solid', width: 1.5},
        itemStyle: {color: '#e53935'},
      });
    }

    return {
      grid: {top: 20, right: 16, bottom: 30, left: 52},
      legend: {show: false},
      tooltip: {
        trigger: 'axis',
        formatter: (params: any) => {
          const p = params[0];
          return `${p.axisValue}h: <b>${p.value}</b> envio${p.value !== 1 ? 's' : ''}`;
        },
      },
      xAxis: {
        type: 'category',
        data: data.map(d => String(d.hour).padStart(2, '0')),
        axisLabel: {fontSize: 11, margin: 10, formatter: (v: string) => `${v}h`},
        axisLine: {lineStyle: {color: '#ccc'}},
        splitLine: {show: false},
      },
      yAxis: {
        type: 'value',
        name: this.t('wahaMonitor.chart.axisY'),
        nameLocation: 'middle',
        nameRotate: 90,
        nameGap: 48,
        nameTextStyle: {fontSize: 14, color: '#888'},
        min: 0,
        max: yMax,
        minInterval: 1,
        axisLabel: {fontSize: 11},
        splitLine: {lineStyle: {color: '#f0f0f0'}},
      },
      series,
    };
  });

  // ── Lifecycle ─────────────────────────────────────────────

  constructor() {
    this.loadAll();
    this.connectSse();
  }

  ngOnInit(): void {
    this.cbTickInterval = setInterval(() => this.cbNow.set(Date.now()), 1000);
    this.statsRefreshInterval = setInterval(() => {
      this.loadStats();
      this.loadHourlyStats();
      this.loadHealthStatus();
    }, 60_000);
  }

  ngOnDestroy(): void {
    this.eventSource?.close();
    this.eventSource = null;
    if (this.cbTickInterval !== null) clearInterval(this.cbTickInterval);
    if (this.statsRefreshInterval !== null) clearInterval(this.statsRefreshInterval);
  }

  // ── Data loading ──────────────────────────────────────────

  private connectSse(): void {
    const token = this.auth.getToken();
    if (!token) return;
    this.eventSource = this.service.connectSse(token);
    this.eventSource.addEventListener('waha-update', () => this.loadAll());
    this.eventSource.onerror = () => {
      this.eventSource?.close();
      this.eventSource = null;
      setTimeout(() => this.connectSse(), 5_000);
    };
  }

  loadAll(): void {
    this.isLoading.set(true);
    this.loadStats();
    this.loadLogs(this.currentPage());
    this.loadQueue();
    this.loadHourlyStats();
    this.loadHealthStatus();
  }

  loadStats(): void {
    this.service.getStats().subscribe({
      next: stats => this.stats.set(stats),
      error: () => this.toast.showError(this._translate.instant('wahaMonitor.errors.loadStats')),
    });
  }

  loadHealthStatus(): void {
    this.service.getHealthStatus().subscribe({
      next: health => this.healthStatus.set(health),
      error: () => {},
    });
  }

  loadLogs(page: number): void {
    this.service.getLogs(page, this.pageSize).subscribe({
      next: res => {
        this.logs.set(res.content);
        this.currentPage.set(res.number);
        this.totalPages.set(res.totalPages);
        this.totalElements.set(res.totalElements);
        this.isLoading.set(false);
      },
      error: () => {
        this.toast.showError(this._translate.instant('wahaMonitor.errors.loadLogs'));
        this.isLoading.set(false);
      },
    });
  }

  loadQueue(): void {
    this.service.getPendingQueue().subscribe({
      next: q => this.queue.set(q),
      error: () => {},
    });
  }

  loadHourlyStats(): void {
    this.service.getHourlyStats().subscribe({
      next: data => this.hourlyStats.set(data),
      error: () => {},
    });
  }

  // ── UI helpers ────────────────────────────────────────────

  openDetail(log: WahaAlertLog): void {
    this.dialog.open(WahaMonitorDetailDialog, {
      panelClass: 'large-dialog',
      data: log,
    });
  }

  onPageChange(event: PageEvent): void {
    this.pageSize = event.pageSize;
    this.loadLogs(event.pageIndex);
  }

  refresh(): void { this.loadAll(); }

  logStatusLabel(status: string): string {
    switch (status) {
      case 'SENT':    return this.t('wahaMonitor.table.status.sent');
      case 'FAILED':  return this.t('wahaMonitor.table.status.failed');
      case 'SKIPPED': return this.t('wahaMonitor.table.status.skipped');
      default:        return status;
    }
  }

  readonly cbInfoTooltip = computed(() => {
    this._langChange();
    return this.t('wahaMonitor.cards.cbInfoTooltip');
  });
}
