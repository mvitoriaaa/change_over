import {ChangeDetectionStrategy, Component, computed, inject, input} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {NgxEchartsDirective} from 'ngx-echarts';
import type {EChartsOption} from 'echarts';
import {map} from 'rxjs';
import {
  DashboardAvgByPartNumber,
  DashboardAvgBySmtLine,
  DashboardBottleneck,
  DashboardCompliance,
  DashboardMonthlyTrend,
} from '../../../../services/dashboard.service';

const TOOLTIP_BASE = {extraCssText: 'z-index: 9999;', appendToBody: true} as const;

const MONTHS_PT = ['Jan', 'Fev', 'Mar', 'Abr', 'Mai', 'Jun', 'Jul', 'Ago', 'Set', 'Out', 'Nov', 'Dez'];
const MONTHS_EN = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const MONTHS_FULL_PT = ['Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho', 'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro'];
const MONTHS_FULL_EN = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];

@Component({
  selector: 'app-dashboard-changeover-charts',
  standalone: true,
  imports: [NgxEchartsDirective, TranslatePipe],
  templateUrl: './dashboard-changeover-charts.html',
  styleUrl: './dashboard-changeover-charts.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DashboardChangeoverCharts {
  private readonly translate = inject(TranslateService);

  avgBySmtLine = input<DashboardAvgBySmtLine[]>([]);
  bottlenecks = input<DashboardBottleneck[]>([]);
  compliance = input<DashboardCompliance | null>(null);
  monthlyTrend = input<DashboardMonthlyTrend[]>([]);
  avgByPartNumber = input<DashboardAvgByPartNumber[]>([]);
  isLoading = input<boolean>(false);

  private readonly currentLang = toSignal(
    this.translate.onLangChange.pipe(map(e => e.lang)),
    {initialValue: this.translate.currentLang ?? 'pt'}
  );

  protected readonly hasSmtLineData = computed(() => this.avgBySmtLine().length > 0);
  protected readonly hasBottleneckData = computed(() => this.bottlenecks().length > 0);
  protected readonly hasComplianceData = computed(() => {
    const c = this.compliance();
    return c != null && (c.onTimeCount > 0 || c.lateCount > 0);
  });
  protected readonly hasMonthlyData = computed(() => this.monthlyTrend().some(d => Number(d.count) > 0));
  protected readonly hasPartNumberData = computed(() => this.avgByPartNumber().length > 0);

  // Chart 1 — Avg by SMT Line (top 5, sorted slowest→fastest, labels on bars)
  protected readonly avgBySmtLineOptions = computed<EChartsOption>(() => {
    const data = [...this.avgBySmtLine()].slice(0, 5).reverse();
    return {
      grid: {left: 12, right: 52, top: 10, bottom: 10, containLabel: true},
      tooltip: {...TOOLTIP_BASE, trigger: 'axis', formatter: (p: any) => `${p[0].name}: ${p[0].value} min`},
      xAxis: {type: 'value', axisLabel: {show: false}},
      yAxis: {type: 'category', data: data.map(d => d.smtLine), axisLabel: {fontSize: 12}},
      series: [{
        type: 'bar',
        data: data.map(d => d.avgMinutes),
        label: {show: true, position: 'right', formatter: (p: any) => `${p.value} min`, fontSize: 11, color: '#555'},
        itemStyle: {color: '#0077ff', borderRadius: [0, 4, 4, 0]},
        barMaxWidth: 28,
      }],
    };
  });

  // Chart 2 — Top 5 Bottlenecks by avg execution time (slowest first)
  protected readonly bottleneckOptions = computed<EChartsOption>(() => {
    const data = [...this.bottlenecks()].slice(0, 5).reverse();
    return {
      grid: {left: 12, right: 52, top: 10, bottom: 10, containLabel: true},
      tooltip: {...TOOLTIP_BASE, trigger: 'axis', formatter: (p: any) => `${data[p[0].dataIndex]?.itemDescription ?? p[0].name}: ${p[0].value} min`},
      xAxis: {type: 'value', axisLabel: {show: false}, minInterval: 1},
      yAxis: {
        type: 'category',
        data: data.map(d => d.itemDescription.length > 22 ? d.itemDescription.substring(0, 22) + '…' : d.itemDescription),
        axisLabel: {fontSize: 11},
      },
      series: [{
        type: 'bar',
        data: data.map(d => d.avgExecutionMinutes),
        label: {show: true, position: 'right', formatter: (p: any) => `${p.value} min`, fontSize: 11, color: '#555'},
        itemStyle: {color: '#F9A825', borderRadius: [0, 4, 4, 0]},
        barMaxWidth: 28,
      }],
    };
  });

  // Chart 3 — Compliance circles
  protected readonly onTimePercent = computed<number>(() => {
    const c = this.compliance();
    const total = (c?.onTimeCount ?? 0) + (c?.lateCount ?? 0);
    if (total === 0) return 0;
    return Math.round(((c?.onTimeCount ?? 0) / total) * 100);
  });

  protected readonly latePercent = computed<number>(() => {
    const c = this.compliance();
    const total = (c?.onTimeCount ?? 0) + (c?.lateCount ?? 0);
    if (total === 0) return 0;
    return Math.round(((c?.lateCount ?? 0) / total) * 100);
  });

  // Chart 4 — Monthly trend (always 6 months, gaps filled with 0, current month highlighted)
  protected readonly monthlyTrendOptions = computed<EChartsOption>(() => {
    const data = this.monthlyTrend();
    const lang = this.currentLang();
    const monthNames = lang === 'en' ? MONTHS_EN : MONTHS_PT;

    // Build lookup from backend data
    const dataMap = new Map<string, number>();
    data.forEach(d => dataMap.set(`${d.year}-${d.month}`, Number(d.count)));

    // Generate fixed 6-month slots ending at current month
    const now = new Date();
    const slots = Array.from({length: 6}, (_, i) => {
      const d = new Date(now.getFullYear(), now.getMonth() - (5 - i), 1);
      return {year: d.getFullYear(), month: d.getMonth() + 1, isCurrent: i === 5};
    });

    const slotValues = slots.map(s => dataMap.get(`${s.year}-${s.month}`) ?? 0);
    const avg = slotValues.reduce((a, b) => a + b, 0) / slotValues.length;

    const fullMonthNames = lang === 'en' ? MONTHS_FULL_EN : MONTHS_FULL_PT;
    return {
      grid: {left: 40, right: 20, top: 24, bottom: 14},
      tooltip: {
        ...TOOLTIP_BASE,
        trigger: 'axis',
        formatter: (p: any) => `${fullMonthNames[slots[p[0].dataIndex]?.month - 1]}: ${p[0].value}`,
      },
      xAxis: {type: 'category', data: slots.map(s => monthNames[s.month - 1]), axisLabel: {fontSize: 11}},
      yAxis: {type: 'value', minInterval: 1, splitNumber: 4},
      series: [{
        type: 'bar',
        data: slots.map((s, i) => ({
          value: slotValues[i],
          itemStyle: {color: s.isCurrent ? '#6fb1f6' : '#0077ff', borderRadius: [4, 4, 0, 0]},
          label: {show: true, position: 'top', fontSize: 11, color: '#555', backgroundColor: '#fff', padding: [1, 1]},
        })),
        barMaxWidth: 40,
        markLine: {
          silent: true,
          z: 1,
          symbol: 'none',
          lineStyle: {color: '#F9A825', type: 'dashed', width: 2},
          label: {
            formatter: `${lang === 'en' ? 'Avg' : 'Média'}: ${Math.round(avg)}`,
            position: 'insideStartTop',
            fontSize: 11,
            color: '#F9A825',
          },
          data: [{yAxis: avg}],
        },
      }],
    };
  });

  // Chart 5 — Avg by Part Number (top 10, slowest first, labels on bars)
  protected readonly avgByPartNumberOptions = computed<EChartsOption>(() => {
    const data = [...this.avgByPartNumber()].slice(0, 5).reverse();
    return {
      grid: {left: 12, right: 52, top: 10, bottom: 10, containLabel: true},
      tooltip: {...TOOLTIP_BASE, trigger: 'axis', formatter: (p: any) => `${data[p[0].dataIndex]?.partNumber ?? p[0].name}: ${p[0].value} min`},
      xAxis: {type: 'value', axisLabel: {show: false}},
      yAxis: {
        type: 'category',
        data: data.map(d => d.partNumber.length > 20 ? d.partNumber.substring(0, 20) + '…' : d.partNumber),
        axisLabel: {fontSize: 11},
      },
      series: [{
        type: 'bar',
        data: data.map(d => d.avgMinutes),
        label: {show: true, position: 'right', formatter: (p: any) => `${p.value} min`, fontSize: 11, color: '#555'},
        itemStyle: {color: '#43A047', borderRadius: [0, 4, 4, 0]},
        barMaxWidth: 28,
      }],
    };
  });

  protected readonly avgDeviationLabel = computed<string>(() => {
    const c = this.compliance();
    if (!c) return '—';
    if (c.avgDeviationMinutes === 0) return '0 min';
    return c.avgDeviationMinutes > 0 ? `+${c.avgDeviationMinutes} min` : `${c.avgDeviationMinutes} min`;
  });
}
