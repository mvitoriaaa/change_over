import {
  AfterViewInit,
  ChangeDetectionStrategy,
  ChangeDetectorRef,
  Component,
  computed,
  inject,
  OnInit,
  signal,
} from '@angular/core';
import {DatePipe, DecimalPipe} from '@angular/common';
import {FormControl, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatSelectModule} from '@angular/material/select';
import {MatTooltipModule} from '@angular/material/tooltip';
import {MatPaginatorIntl, MatPaginatorModule, PageEvent} from '@angular/material/paginator';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {MatDatepickerModule} from '@angular/material/datepicker';
import {MatNativeDateModule} from '@angular/material/core';
import {MatIconModule} from '@angular/material/icon';
import {NgxEchartsDirective} from 'ngx-echarts';
import {EChartsOption} from 'echarts';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {NgxMatTimepickerModule} from 'ngx-mat-timepicker';
import {takeUntilDestroyed, toSignal} from '@angular/core/rxjs-interop';
import {debounceTime, distinctUntilChanged, filter} from 'rxjs/operators';

import {
  AppBreadcrumbComponent,
  BreadcrumbItem
} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../components/app-tittle/app-title.component';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {AppSubtitleFilter} from '../../../components/app-subtitle-filter/app-subtitle-filter';
import {GenericDropdownComponent} from '../../../shared/filter/generic-dropdown/generic-dropdown';
import {NotificationService} from '../../../services/notification-service';
import {CustomPaginatorIntlService} from '../../../services/custom-paginator-intl.service';
import {
  ChecklistDashboardFilterOptions,
  ChecklistDashboardFilters,
  ChecklistDashboardOperationRow,
  ChecklistDashboardRankingSection,
  ChecklistDashboardService,
  ChecklistDashboardSummary,
  ChecklistDashboardTimeSeries,
} from '../../../services/checklist-dashboard.service';
import {DeviceService} from '../../../services/device/device.service';

type SortOption = 'MOST_DELAYED' | 'FASTEST' | 'MOST_OPERATIONS' | 'COMPLIANCE_RATE' | 'MOST_RECENT';
type RankByOption = 'SMT_LINE' | 'PART_NUMBER' | 'DEPARTMENT';
type GroupByOption = 'DAY' | 'WEEK' | 'MONTH' | 'NONE';
type ChartMode = 'time' | 'count';

// Duração direta H:MM (ex.: "05:27" = 5h27min), selecionada via ngx-mat-timepicker em
// formato 24h (sem AM/PM) — o widget é usado apenas como seletor de hh:mm, não representa
// um horário do dia.
const DURATION_PATTERN = /^([0-9]{1,3}):([0-5][0-9])$/;

@Component({
  selector: 'app-checklist-dashboard',
  standalone: true,
  imports: [
    DatePipe,
    DecimalPipe,
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatTooltipModule,
    MatPaginatorModule,
    MatProgressBarModule,
    MatDatepickerModule,
    MatNativeDateModule,
    MatIconModule,
    NgxEchartsDirective,
    NgxMatTimepickerModule,
    TranslatePipe,
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppButtonComponent,
    AppSubtitleFilter,
    GenericDropdownComponent,
  ],
  providers: [{ provide: MatPaginatorIntl, useClass: CustomPaginatorIntlService }],
  templateUrl: './checklist-dashboard.html',
  styleUrl: './checklist-dashboard.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChecklistDashboardComponent implements OnInit, AfterViewInit {
  private readonly service = inject(ChecklistDashboardService);
  private readonly toast = inject(NotificationService);
  private readonly _translate = inject(TranslateService);
  private readonly _langChange = toSignal(this._translate.onLangChange);
  private readonly _cdr = inject(ChangeDetectorRef);


  private readonly deviceService: DeviceService = inject(DeviceService);

  isDesktop = signal(this.deviceService.isDesktop());


  constructor(){
    window.addEventListener('resize', () => {
      this.isDesktop.set(this.deviceService.isDesktop());
    });
  }


  readonly breadcrumbs = signal<BreadcrumbItem[]>([
    { label: '', translateKey: 'sidenav.checklist' },
    { label: '', translateKey: 'sidenav.checklistDashboard' },
  ]);

  readonly pageTitle = computed(() => {
    this._langChange();
    return this._translate.instant('checklistDashboard.title');
  });

  readonly dtFormat = computed(() => {
    this._langChange();
    return this._translate.instant('checklistDashboard.dtFormat');
  });

  // ── Filter options ──────────────────────────────────────────────────────
  filterOptions = signal<ChecklistDashboardFilterOptions>({ departments: [], smtLines: [], partNumbers: [] });

  // app-generic-dropdown exige items como objetos (T extends object) — embrulha as strings
  // planas de smtLines/partNumbers em { value } para reaproveitar o mesmo componente.
  readonly smtLineItems = computed(() => this.filterOptions().smtLines.map(v => ({ value: v })));
  readonly partNumberItems = computed(() => this.filterOptions().partNumbers.map(v => ({ value: v })));

  filterForm = new FormGroup({
    startDate: new FormControl<Date | null>(null),
    endDate: new FormControl<Date | null>(null),
    departmentIds: new FormControl<number[]>([]),
    smtLines: new FormControl<string[]>([]),
    partNumbers: new FormControl<string[]>([]),
  });

  // Snapshot dos filtros efetivamente aplicados (último "Aplicar"/"Limpar" clicado).
  // Usado para reverter o filterForm quando o usuário fecha a sidenav sem aplicar.
  private lastAppliedFilters = this.filterForm.getRawValue();

  sortByControl           = new FormControl<SortOption>('MOST_DELAYED', { nonNullable: true });
  rankByControl           = new FormControl<RankByOption[]>(['SMT_LINE'], { nonNullable: true });
  groupByControl          = new FormControl<GroupByOption>('NONE', { nonNullable: true });
  standardDurationControl = new FormControl<string>('04:00', {
    nonNullable: true,
    validators: [Validators.pattern(DURATION_PATTERN)],
  });

  // Duração padrão fica fora da sidenav — aplica automaticamente ao digitar (com debounce),
  // sem exigir clique em "Aplicar" como os filtros da sidenav. Só recarrega quando o valor
  // já é um H:MM válido, para não disparar requisições com o texto ainda incompleto.
  private readonly _standardDurationSub = this.standardDurationControl.valueChanges.pipe(
    debounceTime(500),
    distinctUntilChanged(),
    filter(() => this.standardDurationControl.valid),
    takeUntilDestroyed(),
  ).subscribe(() => {
    this.pageIndex.set(0);
    this.loadAll();
  });

  readonly sortOptions: { value: SortOption; labelKey: string }[] = [
    { value: 'MOST_DELAYED', labelKey: 'checklistDashboard.sort.MOST_DELAYED' },
    { value: 'FASTEST', labelKey: 'checklistDashboard.sort.FASTEST' },
    { value: 'MOST_OPERATIONS', labelKey: 'checklistDashboard.sort.MOST_OPERATIONS' },
    { value: 'COMPLIANCE_RATE', labelKey: 'checklistDashboard.sort.COMPLIANCE_RATE' },
    { value: 'MOST_RECENT', labelKey: 'checklistDashboard.sort.MOST_RECENT' },
  ];

  readonly rankByOptions: { value: RankByOption; labelKey: string }[] = [
    { value: 'SMT_LINE', labelKey: 'checklistDashboard.rankBy.SMT_LINE' },
    { value: 'PART_NUMBER', labelKey: 'checklistDashboard.rankBy.PART_NUMBER' },
    { value: 'DEPARTMENT', labelKey: 'checklistDashboard.rankBy.DEPARTMENT' },
  ];

  readonly groupByOptions: { value: GroupByOption; labelKey: string }[] = [
    { value: 'DAY', labelKey: 'checklistDashboard.groupBy.DAY' },
    { value: 'WEEK', labelKey: 'checklistDashboard.groupBy.WEEK' },
    { value: 'MONTH', labelKey: 'checklistDashboard.groupBy.MONTH' },
    { value: 'NONE', labelKey: 'checklistDashboard.groupBy.NONE' },
  ];

  // Itens traduzidos para o app-generic-dropdown. Como dependem do signal _langChange,
  // o template se atualiza sozinho assim que as traduções carregam — resolve o select
  // aparecendo em branco no F5 (traduções ainda não carregadas quando o mat-select nativo
  // captura o texto inicial da opção selecionada).
  readonly sortOptionItems = computed(() => {
    this._langChange();
    return this.sortOptions.map(o => ({ value: o.value, label: this._translate.instant(o.labelKey) }));
  });

  readonly rankByOptionItems = computed(() => {
    this._langChange();
    return this.rankByOptions.map(o => ({ value: o.value, label: this._translate.instant(o.labelKey) }));
  });

  readonly groupByOptionItems = computed(() => {
    this._langChange();
    return this.groupByOptions.map(o => ({ value: o.value, label: this._translate.instant(o.labelKey) }));
  });

  private readonly _sortChangeSub = this.sortByControl.valueChanges.pipe(
    takeUntilDestroyed(),
  ).subscribe(value => this.onSortChange(value));

  private readonly _rankByChangeSub = this.rankByControl.valueChanges.pipe(
    takeUntilDestroyed(),
  ).subscribe(value => this.onRankByChange(value));

  private readonly _groupByChangeSub = this.groupByControl.valueChanges.pipe(
    takeUntilDestroyed(),
  ).subscribe(value => this.onGroupByChange(value));

  // ── Filters sidenav ─────────────────────────────────────────────────────
  filtersOpen = signal(false);

  // ── Chart mode ──────────────────────────────────────────────────────────
  chartMode = signal<ChartMode>('time');

  // ── Data signals ────────────────────────────────────────────────────────
  summary = signal<ChecklistDashboardSummary | null>(null);
  timeSeries = signal<ChecklistDashboardTimeSeries[]>([]);
  rankingSections = signal<ChecklistDashboardRankingSection[]>([]);
  operations = signal<ChecklistDashboardOperationRow[]>([]);

  isLoading = signal(false);
  isGeneratingPdf = signal(false);

  // ── Pagination ──────────────────────────────────────────────────────────
  totalElements = signal(0);
  pageIndex = signal(0);
  pageSize = signal(20);

  // ── ECharts ─────────────────────────────────────────────────────────────
  chartOption = computed<EChartsOption>(() => {
    this._langChange();
    const data = this.timeSeries();
    const mode = this.chartMode();
    const sd = this.sd;

    const labels = data.map(d => this.formatPeriodLabel(d.periodLabel));

    if (mode === 'time') {
      const avgHours = data.map(d => d.avgMinutes > 0 ? +(d.avgMinutes / 60).toFixed(2) : 0);
      const onTimeLabel = this._translate.instant('checklistDashboard.timeSeries.onTime');
      const lateLabel   = this._translate.instant('checklistDashboard.timeSeries.delayed');
      const sdLabel     = this._translate.instant('checklistDashboard.timeSeries.standardDuration');
      const sdDisplay   = this.formatDurationLabel(sd);
      const maxAvg = Math.max(...avgHours, 0);
      // Ponto mais alto do gráfico: a barra mais alta OU a linha de duração padrão, o que for
      // maior — a referência para o topo do eixo.
      const highestPoint = Math.max(maxAvg, sd, 0);
      const yAxisInterval = this.computeYAxisInterval(Math.max(highestPoint, 1));
      // No máximo uma linha de grade acima do ponto mais alto: sempre o próximo múltiplo do
      // intervalo estritamente maior que highestPoint (floor+1 garante isso mesmo quando
      // highestPoint já cai exatamente em cima de um múltiplo).
      const yMax = (Math.floor(highestPoint / yAxisInterval) + 1) * yAxisInterval;

      const onTimeData = avgHours.map((v, i) => (data[i].avgMinutes <= sd * 60 ? v : null));
      const lateData   = avgHours.map((v, i) => (data[i].avgMinutes > sd * 60 ? v : null));

      return {
        grid: { left: '0.5%', right: '0.5%', bottom: '48px', top: '8%', containLabel: true },
        legend: { data: [onTimeLabel, lateLabel, sdLabel], bottom: 5 },
        tooltip: {
          trigger: 'axis',
          formatter: (params: any) => {
            const arr = Array.isArray(params) ? params : [params];
            const active = arr.find((p: any) => p.value !== null && p.value !== undefined && typeof p.value === 'number');
            if (!active) return '';
            // "Sem agrupamento" = cada barra é uma única operação, não uma média de várias.
            const durationLabelKey = this.groupByControl.value === 'NONE'
              ? 'checklistDashboard.timeSeries.exactDuration'
              : 'checklistDashboard.timeSeries.avgDuration';
            return `${active.name}<br/>${this._translate.instant(durationLabelKey)}: ${this.formatDurationLabel(active.value)}`;
          },
        },
        xAxis: {
          type: 'category',
          data: labels,
          axisLabel: { fontSize: 10, rotate: data.length > 12 ? 30 : 0 },
        },
        yAxis: {
          type: 'value',
          min: 0,
          max: yMax,
          interval: yAxisInterval,
          axisLabel: { formatter: (v: number) => `${v}h` },
        },
        series: [
          {
            name: onTimeLabel,
            type: 'bar',
            barMaxWidth: 32,
            barMinHeight: 3,
            barGap: '-100%',
            itemStyle: { color: '#0077ff', borderRadius: [4, 4, 0, 0] },
            label: { show: true, position: 'top', fontSize: 9, color: '#555',
                     backgroundColor: '#fff', padding: 0, z: 10,
                     formatter: (p: any) => (p.value != null ? this.formatDurationLabel(p.value) : '') },
            data: onTimeData,
            markLine: {
              silent: true,
              symbol: ['none', 'none'],
              z: 1,
              data: [{ yAxis: sd, name: sdDisplay }],
              lineStyle: { color: '#ff9800', type: 'dashed', width: 2 },
              label: {
                formatter: sdDisplay,
                color: '#ff9800',
                position: 'insideEndTop',
                backgroundColor: '#fff',
                padding: 0,
              },
            },
          },
          {
            name: lateLabel,
            type: 'bar',
            barMaxWidth: 32,
            barMinHeight: 3,
            barGap: '-100%',
            itemStyle: { color: '#e53935', borderRadius: [4, 4, 0, 0] },
            label: { show: true, position: 'top', fontSize: 9, color: '#555',
                     backgroundColor: '#fff', padding: 0, z: 10,
                     formatter: (p: any) => (p.value != null ? this.formatDurationLabel(p.value) : '') },
            data: lateData,
          },
          {
            name: sdLabel,
            type: 'line',
            data: [],
            itemStyle: { color: '#ff9800' },
            lineStyle: { color: '#ff9800', type: 'solid', width: 2 },
            symbol: 'none',
          },
        ],
      };
    }

    // mode === 'count'
    return {
      grid: { left: '0.5%', right: '0.5%', bottom: '48px', top: '5%', containLabel: true },
      tooltip: { trigger: 'axis' },
      legend: {
        data: [
          this._translate.instant('checklistDashboard.timeSeries.operations'),
          this._translate.instant('checklistDashboard.timeSeries.delayed'),
        ],
        bottom: 5,
      },
      xAxis: {
        type: 'category',
        data: labels,
        axisLabel: { fontSize: 10 },
      },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        {
          name: this._translate.instant('checklistDashboard.timeSeries.operations'),
          type: 'bar',
          barMaxWidth: 32,
          barMinHeight: 3,
          data: data.map(d => d.operationCount),
          itemStyle: { color: '#0077ff', borderRadius: [4, 4, 0, 0] },
        },
        {
          name: this._translate.instant('checklistDashboard.timeSeries.delayed'),
          type: 'bar',
          barMaxWidth: 32,
          barMinHeight: 3,
          data: data.map(d => d.lateCount),
          itemStyle: { color: '#e53935', borderRadius: [4, 4, 0, 0] },
        },
      ],
    };
  });

  ngOnInit(): void {
    this.loadFilterOptions();
    this.loadAll();
  }

  ngAfterViewInit(): void {
    setTimeout(() => this._cdr.detectChanges());
  }

  private get sd(): number {
    const hours = this.parseDurationToHours(this.standardDurationControl.value);
    return hours > 0 ? hours : 4;
  }

  /** Converte um texto "H:MM" (duração direta, não horário do dia) para horas decimais. */
  private parseDurationToHours(value: string | null | undefined): number {
    const match = DURATION_PATTERN.exec((value ?? '').trim());
    if (!match) return 4;
    const hours = parseInt(match[1], 10);
    const minutes = parseInt(match[2], 10);
    return hours + minutes / 60;
  }

  private buildFilters(): ChecklistDashboardFilters {
    const v = this.filterForm.value;
    const f: ChecklistDashboardFilters = {};
    if (v.startDate) {
      const d = new Date(v.startDate);
      d.setHours(0, 0, 0, 0);
      f.startDate = d.toISOString();
    }
    if (v.endDate) {
      const d = new Date(v.endDate);
      d.setHours(23, 59, 59, 999);
      f.endDate = d.toISOString();
    }
    if (v.departmentIds?.length) f.departmentIds = v.departmentIds;
    if (v.smtLines?.length) f.smtLines = v.smtLines;
    if (v.partNumbers?.length) f.partNumbers = v.partNumbers;
    return f;
  }

  loadAll(): void {
    this.isLoading.set(true);
    const filters = this.buildFilters();
    const sort  = this.sortByControl.value;
    const rank  = this.rankByControl.value;
    const group = this.groupByControl.value;
    const sd    = this.sd;

    let pending = 4;
    const done = () => { if (--pending === 0) this.isLoading.set(false); };

    this.service.getSummary(filters, sd).subscribe({
      next: s => { this.summary.set(s); done(); },
      error: () => { this.toast.showError(this._translate.instant('errors.loadFailed')); done(); },
    });

    this.service.getTimeSeries(filters, group, sd).subscribe({
      next: ts => { this.timeSeries.set(ts); done(); },
      error: () => done(),
    });

    this.service.getRanking(filters, sort, rank, sd).subscribe({
      next: r => { this.rankingSections.set(r); done(); },
      error: () => done(),
    });

    this.loadOperations(filters, sort, sd);
    done();
  }

  private loadOperations(filters: ChecklistDashboardFilters, sort: string, sd: number): void {
    this.service.getOperations(filters, sort, this.pageIndex(), this.pageSize(), sd).subscribe({
      next: page => {
        this.operations.set(page.content);
        this.totalElements.set(page.totalElements);
      },
      error: () => {},
    });
  }

  hasActiveFilters(): boolean {
    const v = this.filterForm.value;
    return !!(v.startDate || v.endDate || v.departmentIds?.length || v.smtLines?.length || v.partNumbers?.length);
  }

  openFilters(): void {
    this.filtersOpen.set(true);
  }

  closeFilters(): void {
    // Descarta qualquer seleção não aplicada, revertendo para o último estado aplicado —
    // assim a sidenav sempre reabre refletindo apenas filtros já em vigor.
    this.filterForm.reset(this.lastAppliedFilters, { emitEvent: false });
    this.filtersOpen.set(false);
  }

  applyFilters(): void {
    this.lastAppliedFilters = this.filterForm.getRawValue();
    this.filtersOpen.set(false);
    this.pageIndex.set(0);
    this.loadAll();
  }

  clearFilters(): void {
    this.filterForm.reset(
      { startDate: null, endDate: null, departmentIds: [], smtLines: [], partNumbers: [] },
      { emitEvent: false }
    );
    this.lastAppliedFilters = this.filterForm.getRawValue();
    this.filtersOpen.set(false);
    this.pageIndex.set(0);
    this.loadAll();
  }

  onPageChange(e: PageEvent): void {
    this.pageIndex.set(e.pageIndex);
    this.pageSize.set(e.pageSize);
    this.loadOperations(this.buildFilters(), this.sortByControl.value, this.sd);
  }

  onSortChange(_value: SortOption): void {
    this.loadAll();
  }

  onRankByChange(value: RankByOption[]): void {
    const effective = value?.length ? value : ['SMT_LINE' as RankByOption];
    if (!value?.length) {
      this.rankByControl.setValue(effective, { emitEvent: false });
    }
    this.service.getRanking(this.buildFilters(), this.sortByControl.value, effective, this.sd).subscribe({
      next: r => this.rankingSections.set(r),
      error: () => {},
    });
  }

  onGroupByChange(value: GroupByOption): void {
    this.service.getTimeSeries(this.buildFilters(), value, this.sd).subscribe({
      next: ts => this.timeSeries.set(ts),
      error: () => {},
    });
  }

  toggleChartMode(): void {
    this.chartMode.update(m => m === 'time' ? 'count' : 'time');
  }

  generatePdf(): void {
    if (this.isGeneratingPdf()) return;
    this.isGeneratingPdf.set(true);
    this.service.downloadPdf(this.buildFilters(), this.sortByControl.value, this.rankByControl.value, this.sd, this.chartMode())
      .subscribe({
        next: blob => {
          if (blob.size === 0) {
            this.toast.showError(this._translate.instant('errors.fileEmpty'));
            console.error('Falha ao gerar PDF: blob vazio retornado pelo servidor');
            this.isGeneratingPdf.set(false);
            return;
          }
          const url = URL.createObjectURL(blob);
          const windowFeatures = "width=1080,height=720,resizable=yes,scrollbars=yes,status=yes";
          const pdfWindow = window.open(url, '_blank', windowFeatures);

          if (pdfWindow) {
            pdfWindow.focus();

            const checkWindow = setInterval(() => {
              if (pdfWindow.closed) {
                URL.revokeObjectURL(url);
                clearInterval(checkWindow);
              }
            }, 1000);
          } else {
            this.toast.showInfo(this._translate.instant('errors.popupBlocked'));
            URL.revokeObjectURL(url);
          }
          this.isGeneratingPdf.set(false);
        },
        error: () => {
          this.toast.showError(this._translate.instant('errors.loadFailed'));
          this.isGeneratingPdf.set(false);
        },
      });
  }

  private loadFilterOptions(): void {
    this.service.getFilterOptions().subscribe({
      next: opts => this.filterOptions.set(opts),
      error: () => {},
    });
  }

  formatPeriodLabel(label: string): string {
    if (/^\d{4}-\d{2}-\d{2}$/.test(label)) {
      const [year, month, day] = label.split('-');
      const isPt = this._translate.currentLang !== 'en';
      return isPt ? `${day}/${month}/${year}` : `${month}/${day}/${year}`;
    }
    if (/^\d{4}-\d{2}$/.test(label)) {
      const [year, month] = label.split('-');
      return `${month}/${year}`;
    }
    return label;
  }

  formatMinutes(minutes: number): string {
    if (!minutes || minutes <= 0) return '—';
    const h = Math.floor(minutes / 60);
    const m = minutes % 60;
    if (h > 0 && m > 0) return `${h}h ${String(m).padStart(2, '0')}min`;
    return h > 0 ? `${h}h` : `${m}min`;
  }

  /** Escolhe um espaçamento (em horas) entre as linhas do eixo Y proporcional ao range de
   * dados, para não poluir o gráfico com uma linha horizontal a cada hora. */
  private computeYAxisInterval(yMax: number): number {
    const candidates = [1, 2, 3, 4, 6, 8, 12, 24];
    for (const step of candidates) {
      if (yMax / step <= 6) return step;
    }
    return Math.ceil(yMax / 6);
  }

  /** Formata horas decimais (ex.: 3.333) como "3h 20min" para exibição no gráfico. */
  private formatDurationLabel(hours: number): string {
    return this.formatMinutes(Math.round(hours * 60));
  }

  complianceClass(rate: number): string {
    return rate >= 80 ? 'compliance-high' : 'compliance-low';
  }
}
