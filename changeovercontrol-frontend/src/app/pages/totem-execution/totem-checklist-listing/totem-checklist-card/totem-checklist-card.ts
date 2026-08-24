import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  OnDestroy,
  OnInit,
  signal,
} from '@angular/core';
import {ChecklistCardData} from '../../../../services/checklist/checklist-execution-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {AppButtonComponent} from '../../../../components/app-button/app-button.component';
import {NgxEchartsDirective} from 'ngx-echarts';
import {NgStyle} from '@angular/common';
import {EChartsOption} from 'echarts';
import {Router} from '@angular/router';
import {MatCard} from '@angular/material/card';
import {ChecklistTimeService} from '../../../../services/checklist/checklist-time-service';
import {Subscription} from 'rxjs';
import {AppChecklistToggle} from '../../../../components/app-checklist-toggle/app-checklist-toggle';
import {AppGraphChecklist} from '../../../../components/app-graph-checklist/app-graph-checklist';
import {IChecklistExecution} from '../../../../models/checklist-execution';
import {MatTooltipModule} from '@angular/material/tooltip';

@Component({
  selector: 'app-totem-checklist-card',
  imports: [
    TranslatePipe,
    AppButtonComponent,
    NgxEchartsDirective,
    NgStyle,
    MatCard,
    AppChecklistToggle,
    AppGraphChecklist,
    MatTooltipModule
  ],
  templateUrl: './totem-checklist-card.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  styleUrl: './totem-checklist-card.scss',
  providers: [ChecklistTimeService]
})
export class TotemChecklistCard implements OnInit, OnDestroy {

  readonly checklist = input.required<ChecklistCardData>();
  readonly executionDetailsInput = input<IChecklistExecution | null>(null);
  readonly timer = inject(ChecklistTimeService);
  private readonly router = inject(Router);
  private translate = inject(TranslateService);

  readonly executionDetails = signal<IChecklistExecution | null>(null);

  constructor() {
    effect(() => {
      const execution = this.executionDetailsInput();
      if (execution) {
        this.executionDetails.set(execution);
      }
    });
  }

  private readonly _criticalPathSeconds = computed(() => {
    const execution = this.executionDetails();
    if (!execution) return null;
    return this.calculateCriticalPathSeconds(execution);
  });

  public showGauge = true;
  private chartRefresh = signal(0);

  public onViewChange(showGauge: boolean): void {
    this.showGauge = showGauge;
    if (showGauge) {
      this.chartRefresh.update(v => v + 1);
    }
  }

  private sub?: Subscription;

  deadlineSec = 0;
  delaySec = 0;
  criticalSec = 0;

  private translationTrigger = signal(0);

  ngOnInit(): void {
    const startTime = this.checklist().startTime;
    const estimated = this.checklist().estimatedTime;

    this.timer.start(startTime);

    const limitInSeconds = this.timer.parseEstimatedTimeToSeconds(estimated);
    this.calculateLimit(limitInSeconds);

    this.sub = this.translate.stream([
      'actions.deadline',
      'actions.delay',
      'actions.critical'
    ]).subscribe(() => {
      this.translationTrigger.update(v => v + 1);
    });
  }

  ngOnDestroy(): void {
    this.timer.stop();
    this.sub?.unsubscribe();
  }

  readonly gaugeOption = computed<EChartsOption>(() => {
    this.translationTrigger();
    this.chartRefresh();
    return this.buildEchartsOption(this.timer.elapsedForGauge());
  });

  readonly gaugeBorderColor = computed<string>(() => {
    const elapsed = this.timer.elapsedSeconds();
    if (elapsed <= this.deadlineSec) return '#43A047';
    if (elapsed <= this.delaySec) return '#F9A825';
    return '#E53935';
  });

  readonly elapsedLabel = computed(() => this.timer.elapsedForGauge());

  readonly delayLabel = computed(() => {
    const delay = Math.max(0, this.timer.elapsedSeconds() - this.deadlineSec);
    return this.parseSecondsToEstimatedTime(delay);
  });

  readonly delayStyleClass = computed(() => {
    const elapsed = this.timer.elapsedSeconds();
    if (elapsed <= this.deadlineSec) return 'deadline';
    if (elapsed <= this.delaySec) return 'delay';
    return 'critical';
  });

  readonly estimatedFinishLabel = computed(() => {
    this.timer.elapsedForGauge();
    this.translationTrigger();

    const criticalPath = this._criticalPathSeconds();

    let estimatedFinish: Date;

    if (criticalPath === null) {
      const start = new Date(this.checklist().startTime);
      const estimated = this.timer.parseEstimatedTimeToSeconds(this.checklist().estimatedTime);
      estimatedFinish = new Date(start.getTime() + estimated * 1000);
    } else {
      estimatedFinish = new Date(Date.now() + criticalPath * 1000);
    }

    const isEnglish = (this.translate.currentLang ?? 'pt') === 'en';
    const locale = isEnglish ? 'en-US' : 'pt-BR';
    const dateLabel = estimatedFinish.toLocaleDateString(locale, { day: '2-digit', month: '2-digit' });
    const timeLabel = estimatedFinish.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' }).replace(':', 'h ') + 'min';
    return `${dateLabel} | ${timeLabel}`;
  });

  private parseSecondsToEstimatedTime(seconds: number): string {
    const hours = Math.floor(seconds / 3600);
    const minutes = Math.floor((seconds % 3600) / 60);
    const formattedMinutes = minutes.toString().padStart(2, '0');
    return `${hours}h ${formattedMinutes}min`;
  }

  private calculateLimit(limit: number) {
    this.deadlineSec = limit;
    this.delaySec = limit + (limit * 0.5);
    this.criticalSec = this.delaySec + (limit * 0.5);
  }

  private formatAxisRichLabel(seconds: number, type: string): string {
    let totalMinutes = Math.round(seconds / 60);

    // 🔥 base mínima
    if (totalMinutes < 1) {
      totalMinutes = 1;
    }

    // 🔥 progressão inteligente
    if (type === 'delay') {
      totalMinutes = Math.max(totalMinutes, 2);
    }

    if (type === 'critical') {
      totalMinutes = Math.max(totalMinutes, 3);
    }

    const h = Math.floor(totalMinutes / 60);
    const m = totalMinutes % 60;

    const hFormatted = String(h).padStart(2, '0');
    const mFormatted = String(m).padStart(2, '0');

    return `
  {${type}H|${hFormatted}}
  {${type}HUnit|h}
  {${type}M|${mFormatted}}
  {${type}MUnit|min}
  `;
  }


  private buildEchartsOption(elapsed: string): EChartsOption {
    const value = this.timer.parseEstimatedTimeToSeconds(elapsed) / 3600;
    return {
      series: [
        {
          type: 'gauge',
          center: ['48%', '80%'],
          radius: '100%',
          startAngle: 180,
          endAngle: 0,
          min: 0,
          max: this.criticalSec / 3600,
          splitNumber: 4,
          itemStyle: {
            color: '#002B5C',
          },
          progress: {
            roundCap: false,
            width: 18
          },
          pointer: {
            icon: 'path://M2090.36389,615.30999 L2090.36389,615.30999 C2091' +
              '.48372,615.30999 2092.40383,616.194028 2092.44859,617.312956 ' +
              'L2096.90698,728.755929 C2097.05155,732.369577 2094.2393,735.416212 ' +
              '2090.62566,735.56078 C2090.53845,735.564269 2090.45117,735.566014 2090.36389,735.566014' +
              ' L2090.36389,735.566014 C2086.74736,735.566014 2083.81557,732.63423 2083.81557,729.017692 ' +
              'C2083.81557,728.930412 2083.81732,728.84314 2083.82081,728.755929 L2088.2792,617.312956' +
              ' C2088.32396,616.194028 2089.24407,615.30999 2090.36389,615.30999 Z',
            length: '100%',
            width: 16,
            offsetCenter: [0, 0]
          },
          axisLine: {
            roundCap: false,
            lineStyle: {
              width: 60,
              color: [
                [this.deadlineSec / this.criticalSec, '#43A047'],
                [this.delaySec / this.criticalSec, '#F9A825'],
                [1, '#E53935']
              ]
            }
          },
          splitLine: {
            show: false,
            distance: 0,
            length: 10
          },
          axisTick: {
            show: false
          },
          axisLabel: {
            distance: -25,
            formatter: (val: number) => {
              const tickSeconds = Math.round((val * 3600) + 0.001);

              if (tickSeconds === this.deadlineSec) {
                return `{deadlineMark||} ${this.formatAxisRichLabel(this.deadlineSec, 'deadline')}`;
              }
              if (tickSeconds === this.delaySec) {
                return `{delayMark|╱ } ${this.formatAxisRichLabel(this.delaySec, 'delay')}`;
              }
              if (tickSeconds === this.criticalSec) {
                return `{criticalMark|—} ${this.formatAxisRichLabel(this.criticalSec, 'critical')}`;
              }
              return '';
            },

            rich: {
              // 🔵 DEADLINE
              deadlineMark: {
                color: '#43A047',
                fontSize: 18,
                padding: [0, -1, 0, 0]
              },
              deadlineH: {
                fontSize: 18,
                fontWeight: 350,
                padding: [-65, 50, 0, 0],
                color: '#000'
              },
              deadlineHUnit: {
                fontSize: 14,
                padding: [-87, 20, 0, 0],
                color: '#666'
              },
              deadlineM: {
                fontSize: 18,
                fontWeight: 350,
                padding: [-113, -15, 0, 0],
                color: '#000'
              },
              deadlineMUnit: {
                fontSize: 14,
                padding: [-135, -62, 0, 0],
                color: '#666'
              },

              // 🟡 DELAY
              delayMark: {
                color: '#F9A825',
                fontSize: 22,
                padding: [76, -11, 0, -200]
              },
              delayH: {
                fontSize: 18,
                fontWeight: 350,
                padding: [-60, -25, 0, 0],
                color: '#000'
              },
              delayHUnit: {
                fontSize: 14,
                padding: [-121, -34, -40, 0],
                color: '#666'
              },
              delayM: {
                fontSize: 18,
                fontWeight: 350,
                padding: [-108, -59, 0, 0],
                color: '#000'
              },
              delayMUnit: {
                fontSize: 14,
                padding: [-129, -84, 0, 0],
                color: '#666'
              },

              // 🔴 CRITICAL
              criticalMark: {
                color: '#E53935',
                fontSize: 20,
                padding: [61, -6, 0, 0]
              },
              criticalH: {
                fontSize: 18,
                fontWeight: 350,
                padding: [-30, -30, 0, 0],
                color: '#000'
              },
              criticalHUnit: {
                fontSize: 14,
                padding: [-51, -39, 0, 0],
                color: '#666'
              },
              criticalM: {
                fontSize: 18,
                fontWeight: 350,
                padding: [-77, -62, 0, 0],
                color: '#000'
              },
              criticalMUnit: {
                fontSize: 14,
                padding: [-100, -88, 0, 0],
                color: '#666'
              }
            }
          },
          detail: {
            show: false
          },
          title: {
            show: false
          },
          data: [
            {
              value: value,
            }
          ]
        }
      ]
    };
  }

  private parseActivityTimeToSeconds(time: string): number {
    const parts = time.split(':');
    return (Number(parts[0] ?? 0) * 3600) + (Number(parts[1] ?? 0) * 60) + Number(parts[2] ?? 0);
  }

  private getItemDuration(itemId: number, execution: IChecklistExecution): number {
    const item = execution.checklist.itensChecklist.find(i => i.id === itemId);
    if (!item) return 0;

    const result = execution.results.find(r => r.checklistItem.id === itemId);
    if (result?.startTime && result?.endTime) {
      return Math.max(1, Math.round((new Date(result.endTime).getTime() - new Date(result.startTime).getTime()) / 1000));
    }

    return this.parseActivityTimeToSeconds(item.activityTime);
  }

  private calculateCriticalPathSeconds(execution: IChecklistExecution): number {
    const items = execution.checklist.itensChecklist;
    const cache = new Map<number, number>();

    const dfs = (itemId: number): number => {
      const cached = cache.get(itemId);
      if (cached != null) return cached;

      const item = items.find(i => i.id === itemId);
      if (!item) return 0;

      const duration = this.getItemDuration(itemId, execution);
      const children = items.filter(i => i.requirements.some(r => r.id === itemId));
      const maxChild = children.length ? Math.max(...children.map(c => dfs(c.id))) : 0;
      const total = duration + maxChild;

      cache.set(itemId, total);
      return total;
    };

    const roots = items.filter(i => i.requirements.length === 0);
    if (!roots.length) return 0;

    return Math.max(...roots.map(r => dfs(r.id)));
  }

  onView(item: number): void {
    this.router.navigate(['/totem', item]);
  }

  onViewOccurrences(): void {
    this.router.navigate(['/totem/ocorrencias'], {
      queryParams: {
        woSap: this.checklist().woSap,
        smtLine: this.checklist().lineName,
        partNumber: this.checklist().partNumber,
      }
    });
  }
}
