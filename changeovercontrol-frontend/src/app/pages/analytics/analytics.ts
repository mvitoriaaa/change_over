import {Component, computed, effect, inject, signal} from '@angular/core';
import {DashboardFilters, DashboardFilterState} from '../dashboard/dashboard-filters/dashboard-filters';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {switchMap} from 'rxjs/operators';

import {SemanticFilters, SemanticResponse, SemanticService} from '../../services/analytics/semantic-service';


import {DashboardFilterOptions, DashboardPeriod, DashboardService} from '../../services/dashboard.service';
import {AppPanelTitle} from '../../shared/components/app-panel-title/app-panel-title';
import {TranslatePipe} from '@ngx-translate/core';
import {AnalyticsCard} from '../../components/analytics-card/analytics-card';
import {AnalyticsGraph} from '../../components/analytics-graph/analytics-graph';
import {AnalyticsComparison} from '../../components/analytics-comparison/analytics-comparison';
import {AnalyticsTable} from '../../components/analytics-table/analytics-table';
import {AnalyticsSession, AnalyticsSessionItem} from '../../components/analytics-session/analytics-session';
import {
  AnalyticsChangeoverDetail,
  AnalyticsChangeoverDetailItem
} from '../../components/analytics-detail/analytics-detail';

@Component({
  selector: 'app-analytics',
  imports: [
    DashboardFilters,
    AppPanelTitle,
    TranslatePipe,
    AnalyticsCard,
    AnalyticsGraph,
    AnalyticsComparison,
    AnalyticsTable,
    AnalyticsSession,
    AnalyticsChangeoverDetail
  ],
  templateUrl: './analytics.html',
  styleUrl: './analytics.scss',
})

export class Analytics {

  protected changeoverDetails: AnalyticsChangeoverDetailItem[] = [
    {
      woSap: '2882',
      partNumber: 'AUT28820',
      smtLine: 'MAO2882',
      patterns: ['P-02', 'P-04', 'P-01', 'P-06'],
      newOccurrences: 0,
      semanticStatus: 'recognized',
    },
    {
      woSap: '28820',
      partNumber: 'AVMH2882',
      smtLine: 'MAO2882',
      patterns: ['P-03', 'P-08', 'P-04'],
      newOccurrences: 1,
      semanticStatus: 'partial',
    },
    {
      woSap: '49330',
      partNumber: 'AUT49330',
      smtLine: 'MAO4933',
      patterns: ['P-02', 'P-11', 'P-12'],
      newOccurrences: 3,
      semanticStatus: 'partial',
    },
    {
      woSap: '4933',
      partNumber: 'AUT4933',
      smtLine: 'MAO4933',
      patterns: ['P-10', 'P-07'],
      newOccurrences: 0,
      semanticStatus: 'recognized',
    },
    {
      woSap: '33090',
      partNumber: 'AUT33090',
      smtLine: 'MAO3309',
      patterns: [],
      newOccurrences: 1,
      semanticStatus: 'new',
    },
  ];

  protected newOccurrences: AnalyticsSessionItem[] = [
    {
      label: '07/16',
      percentage: 5,
      value: 1,
      status: 'success',
    },
    {
      label: '07/14',
      percentage: 10,
      value: 2,
      status: 'success',
    },
    {
      label: '07/10',
      percentage: 25,
      value: 5,
      status: 'warning',
    },
    {
      label: '07/08',
      percentage: 45,
      value: 9,
      status: 'warning',
    },
    {
      label: '07/05',
      percentage: 65,
      value: 13,
      status: 'danger',
    },
    {
      label: '07/03',
      percentage: 85,
      value: 17,
      status: 'danger',
    },
  ];
  protected sessionPatterns: AnalyticsSessionItem[] = [
    {
      label: '07/16',
      percentage: 95,
      mape: 14,
      status: 'success',
    },
    {
      label: '07/14',
      percentage: 88,
      mape: 19,
      status: 'success',
    },
    {
      label: '07/10',
      percentage: 78,
      mape: 24,
      status: 'success',
    },
    {
      label: '07/08',
      percentage: 55,
      mape: 34,
      status: 'warning',
    },
    {
      label: '07/05',
      percentage: 46,
      mape: 43,
      status: 'warning',
    },
    {
      label: '07/03',
      percentage: 32,
      mape: 58,
      status: 'danger',
    },
  ];

  protected patternMatrix = [
    {
      pattern: 'P-02 · Stencil (falha física)',
      tooltip: 'Cola do stencil solta, causando vazamento de pasta.',
      values: {
        mao05: 15,
        mao7407: 8,
        mao4933: 5,
        mao02: 2,
        mao1191: 1,
      },
    },
    {
      pattern: 'P-08 · Pasta (excesso)',
      values: {
        mao05: 6,
        mao7407: 5,
        mao4933: 11,
        mao02: 3,
        mao1191: 2,
      },
    },
    {
      pattern: 'P-03 · Reflow (equipamento)',
      values: {
        mao05: 3,
        mao7407: 8,
        mao4933: 2,
        mao02: 14,
        mao1191: 1,
      },
    },
    {
      pattern: 'P-06 · AOI (câmera)',
      values: {
        mao05: 5,
        mao7407: 2,
        mao4933: 3,
        mao02: 1,
        mao1191: 7,
      },
    },
    {
      pattern: 'P-09 · Barcode',
      values: {
        mao05: 1,
        mao7407: 1,
        mao4933: 2,
        mao02: 1,
        mao1191: 4,
      },
    },
  ];

  protected patternColumns = [
    { field: 'mao05', header: 'MAO05 / PT6855' },
    { field: 'mao7407', header: 'MA07407 / AUT7407' },
    { field: 'mao4933', header: 'MAO4933 / AUT49330' },
    { field: 'mao02', header: 'MAO02 / DCINJ' },
    { field: 'mao1191', header: 'MAO1191 / AUT1191' },
  ];

  protected monthlyComparison = [
    { label: 'Fev', recognized: 18, new: 22 },
    { label: 'Mar', recognized: 12, new: 10 },
    { label: 'Abr', recognized: 16, new: 12 },
    { label: 'Mai', recognized: 25, new: 8 },
    { label: 'Jun', recognized: 38, new: 6 },
    { label: 'Jul', recognized: 65, new: 10 },
  ];

  protected partNumberFrequency = [
    {
      title: 'PT6855',
      value: '47',
      percentage: 95,
    },
    {
      title: 'AUT7407',
      value: '41',
      percentage: 82,
    },
    {
      title: 'AUT49330',
      value: '32',
      percentage: 64,
    },
    {
      title: 'DCINJ',
      value: '20',
      percentage: 38,
    },
    {
      title: 'AUT1191',
      value: '9',
      percentage: 18,
    },
  ];
  protected recognitionRate= [
    {
      title: 'MA005',
      value: '94%',
      percentage: 94,
    },
    {
      title: 'MA07407',
      value: '88%',
      percentage: 88,
    },
    {
      title: 'MA04933',
      value: '82%',
      percentage: 82,
    },
    {
      title: 'MA002',
      value: '71%',
      percentage: 71,
    },
    {
      title: 'MA01191',
      value: '58%',
      percentage: 58,
    },
  ];

  protected affectedActivities = [
    {
      badge: 'P-02',
      tooltip: 'Falha física no stencil utilizada durante o processo de impressão da pasta de solda.',
      title: 'Stencil (falha física)',
      value: '42 at.',
      percentage: 95,
    },
    {
      badge: 'P-03',
      tooltip: 'Falhas associadas ao processo ou equipamento de reflow.',
      title: 'Reflow (equipamento)',
      value: '34 at.',
      percentage: 80,
    },
    {
      badge: 'P-04',
      tooltip: 'Problemas relacionados ao equipamento Pick and Place durante a montagem.',
      title: 'Pick and Place',
      value: '28 at.',
      percentage: 67,
    },
    {
      badge: 'P-08',
      tooltip: 'Excesso de pasta de solda identificado na inspeção do processo.',
      title: 'Pasta (excesso)',
      value: '23 at.',
      percentage: 52,
    },
    {
      badge: 'P-06',
      tooltip: 'Ocorrências registradas pela inspeção AOI durante a produção.',
      title: 'AOI (câmera)',
      value: '16 at.',
      percentage: 35,
    },
    {
      badge: 'P-09',
      tooltip: 'Problemas de leitura, rastreabilidade ou identificação por código de barras.',
      title: 'Barcode',
      value: '8 at.',
      percentage: 18,
    },
  ];

  protected frequentPatterns = [
    {
      badge: 'P-02',
      tooltip: 'Falha física no stencil utilizada durante o processo de impressão da pasta de solda.',
      title: 'Stencil (falha física)',
      value: '38 x',
      percentage: 90,
    },
    {
      badge: 'P-04',
      tooltip: 'Problemas relacionados ao equipamento Pick and Place durante a montagem.',
      title: 'Pick and Place',
      value: '32 x',
      percentage: 75,
    },
    {
      badge: 'P-08',
      tooltip: 'Excesso de pasta de solda identificado na inspeção do processo.',
      title: 'Pasta (excesso)',
      value: '27 x',
      percentage: 65,
    },
    {
      badge: 'P-03',
      tooltip: 'Falhas associadas ao processo ou equipamento de reflow.',
      title: 'Reflow (equipamento)',
      value: '23 x',
      percentage: 55,
    },
    {
      badge: 'P-06',
      tooltip: 'Ocorrências registradas pela inspeção AOI durante a produção.',
      title: 'AOI (câmera)',
      value: '16 x',
      percentage: 35,
    },
    {
      badge: 'P-09',
      tooltip: 'Problemas de leitura, rastreabilidade ou identificação por código de barras.',
      title: 'Barcode',
      value: '8 x',
      percentage: 18,
    },
  ];
  private mapPeriodToDays(period: DashboardPeriod): number {
    switch (period) {
      case '30d':
        return 30;

      case '7d':
        return 7;

      case '6m':
        return 180;

      case '1y':
        return 365;

      default:
        return 180;
    }
  }


  private readonly semanticService = inject(SemanticService);

  protected readonly semanticFilters = computed<SemanticFilters>(() => ({
    dias: this.mapPeriodToDays(this.period()),
    linha_id: this.smtLines()[0] || undefined,
    part_number: this.partNumbers()[0] || undefined,
  }));

  protected readonly semanticData = toSignal<SemanticResponse | null>(
    toObservable(this.semanticFilters).pipe(
      switchMap(filters =>
        this.semanticService.getSemanticData(filters)
      )
    ),
    {
      initialValue: null,
    }
  );

  private readonly dashboardService = inject(DashboardService);

  protected readonly period = signal<DashboardPeriod>('6m');
  protected readonly smtLines = signal<string[]>([]);
  protected readonly partNumbers = signal<string[]>([]);

  private readonly refreshTick = signal(0);
  private readonly _filterOptions = toSignal(
    toObservable(this.refreshTick).pipe(
      switchMap(() => this.dashboardService.getFilterOptions())
    ),
    {initialValue: {smtLines: [], partNumbers: []} as DashboardFilterOptions}
  );
  protected readonly smtLineFilterOptions = computed(() => this._filterOptions()?.smtLines ?? []);
  protected readonly partNumberFilterOptions = computed(() => this._filterOptions()?.partNumbers ?? []);
  protected readonly lastUpdated = signal<Date | null>(null);


  protected manualRefresh(): void {
    this.refreshTick.update(v => v + 1);
  }

  protected onFiltersChange(state: DashboardFilterState): void {
    this.period.set(state.period);
    this.smtLines.set(state.smtLines);
    this.partNumbers.set(state.partNumbers);
  }

  constructor() {
    effect(() => {
      // console.log('Semantic Response:', this.semanticData());
    });
  }


}
