import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  HostListener,
  inject,
  Input,
  input,
  OnDestroy,
  OnInit,
  signal,
} from '@angular/core';
import {ChecklistCardData, ChecklistExecutionService} from '../../services/checklist/checklist-execution-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {AppButtonComponent} from '../app-button/app-button.component';
import {NgxEchartsDirective} from 'ngx-echarts';
import {NgStyle} from '@angular/common';
import {EChartsOption} from 'echarts';
import {Router} from '@angular/router';
import {MatCard} from '@angular/material/card';
import {MatTooltipModule} from '@angular/material/tooltip';
import {ChecklistTimeService} from '../../services/checklist/checklist-time-service';
import {Subscription} from 'rxjs';
import {AppGraphChecklist} from '../app-graph-checklist/app-graph-checklist';
import {AppChecklistToggle} from '../app-checklist-toggle/app-checklist-toggle';


import {AppChecklistBadge} from '../app-checklist-badge/app-checklist-badge';

import {AuthService} from '../../services/auth.service';


import {WebsocketService} from '../../shared/websocket/services/websocket.service';


import {DeviceService} from '../../services/device/device.service';

import {IChecklistExecution,} from '../../models/checklist-execution';
import {LayoutService} from '../../services/sidenav/sidenav.service';


@Component({
  selector: 'app-checklist-card',
  imports: [
    TranslatePipe,
    AppButtonComponent,
    NgxEchartsDirective,
    NgStyle,
    MatCard,
    MatTooltipModule,
    AppGraphChecklist,
    AppChecklistToggle,
    AppChecklistBadge
  ],
  templateUrl: './checklist-card.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  styleUrl: './checklist-card.scss',
  providers: [ChecklistTimeService]
})
export class ChecklistCard implements OnInit, OnDestroy {

  readonly checklist = input.required<ChecklistCardData>();
  readonly executionDetailsInput =
    input<IChecklistExecution | null>(null);


  readonly timer = inject(ChecklistTimeService);
  private readonly router = inject(Router);
  private translate = inject(TranslateService);

  private deviceService = inject(DeviceService);
  private readonly layoutService = inject(LayoutService);

  private readonly orientationTrigger = signal(0);

  @HostListener('window:resize')
  onResize(): void {

    this.isTablet = this.deviceService.isTablet();
    this.isPortrait = this.deviceService.isPortrait();
    this.isDesktop = this.deviceService.isDesktop();

    this.orientationTrigger.update(v => v + 1);
  }

  isTablet = false;
  isPortrait = false;
  isDesktop = false;

  public showGauge = true;

  @Input()
  public compareView = false;

  public onViewChange(showGauge: boolean): void {
    this.showGauge = showGauge;

    if (showGauge) {
      this.chartRefresh.update(v => v + 1);
    }
  }

  private sub?: Subscription;
  private translations: any = {};

  deadline = '0h';
  delay = '0h';
  critical = '0h';

  deadlineSec = 0;
  delaySec = 0;
  criticalSec = 0;

  constructor() {
    effect(() => {
      const execution =
        this.executionDetailsInput();

      if (execution) {
        this.executionDetails.set(execution);
      }

    });

  }

  private readonly checklistExecutionService =
    inject(ChecklistExecutionService);

  readonly executionDetails =
    signal<IChecklistExecution | null>(null);


  readonly estimatedFinishLabel = computed(() => {
    const elapsed =
      this.timer.elapsedForGauge();

    // console.log(
    //   '[ESTIMATED RECALCULOU]',
    //   elapsed
    // );

    const execution =
      this.executionDetails();

    let estimatedFinish: Date;

    if (!execution) {
      const start =
        new Date(this.checklist().startTime);

      const estimated =
        this.timer.parseEstimatedTimeToSeconds(
          this.checklist().estimatedTime
        );

      estimatedFinish =
        new Date(
          start.getTime() +
          estimated * 1000
        );
    } else {
      const criticalPathSeconds =
        this.calculateCriticalPathSeconds(
          execution
        );

      estimatedFinish =
        new Date(
          Date.now() +
          criticalPathSeconds * 1000
        );
    }

    const dateLabel =
      estimatedFinish.toLocaleDateString(
        'pt-BR',
        {
          day: '2-digit',
          month: '2-digit'
        }
      );

    const timeLabel =
      estimatedFinish
        .toLocaleTimeString(
          'pt-BR',
          {
            hour: '2-digit',
            minute: '2-digit'
          }
        )
        .replace(':', 'h ') + 'min';

    return `${dateLabel} | ${timeLabel}`;
  });

  private translationTrigger = signal(0);

  private chartRefresh = signal(0);


  private readonly websocket = inject(WebsocketService);
  private websocketSub?: Subscription;

  private readonly authService = inject(AuthService);
  public hasRole = false;

  ngOnInit(): void {

    // if (!this.executionDetailsInput()) {
    //
    //   this.checklistExecutionService
    //     .getChecklistExecutionById(this.checklist().id)
    //     .then(result => {
    //
    //       this.executionDetails.set(result);
    //
    //     });
    //
    // }

    // console.log(
    //     '[CARD USING PARENT DATA]',
    //     this.executionDetailsInput()
    // );



    this.hasRole = this.authService.hasRole(
      'ADMIN',
      'COORDINATOR_CHECKLIST_OPERATOR',
      'MANAGER_CHECKLIST_OPERATOR'
    );

    const startTime = this.checklist().startTime;
    const estimated = this.checklist().estimatedTime;

    this.timer.start(startTime);

    const limitInSeconds =
      this.timer.parseEstimatedTimeToSeconds(estimated);

    this.CalculateLimit(limitInSeconds);

    this.sub = this.translate.stream([
      'actions.deadline',
      'actions.delay',
      'actions.critical'
    ]).subscribe(translations => {
      this.translations = translations;
      this.translationTrigger.update(v => v + 1);
    });
    this.isTablet = this.deviceService.isTablet();
    this.isPortrait = this.deviceService.isPortrait();
    this.isDesktop = this.deviceService.isDesktop();

  }
  ngOnDestroy(): void {
    this.timer.stop();
    this.sub?.unsubscribe();
    this.websocketSub?.unsubscribe();

    // console.log('[GRAPH DESTROYED]');

  }


  readonly gaugeOption = computed<EChartsOption>(() => {

    this.translationTrigger();
    this.chartRefresh();
    this.orientationTrigger();

    // reage ao abre/fecha do menu
    this.layoutService.menuCollapsed();

    return this.buildEchartsOption(
      this.timer.elapsedForGauge()
    );
  });

  readonly gaugeBorderColor = computed<string>(() => {
    return this.resolveGaugeBorderColor(this.timer.elapsedForGauge());
  });


  private parseActivityTimeToSeconds(time: string): number {

    const parts = time.split(':');

    const hours = Number(parts[0] ?? 0);
    const minutes = Number(parts[1] ?? 0);
    const seconds = Number(parts[2] ?? 0);

    return (
      hours * 3600 +
      minutes * 60 +
      seconds
    );

  }

  private getItemDuration(
    itemId: number,
    execution: IChecklistExecution
  ): number {

    const item = execution.checklist.itensChecklist
      .find(i => i.id === itemId);

    if (!item) {
      return 0;
    }

    const result = execution.results
      .find(r => r.checklistItem.id === itemId);

    if (
      result?.startTime &&
      result?.endTime
    ) {

      const start =
        new Date(result.startTime).getTime();

      const end =
        new Date(result.endTime).getTime();

      return Math.max(
        1,
        Math.round((end - start) / 1000)
      );
    }

    return this.parseActivityTimeToSeconds(
      item.activityTime
    );

  }

  private calculateCriticalPathSeconds(
    execution: IChecklistExecution
  ): number {

    const items =
      execution.checklist.itensChecklist;

    const cache =
      new Map<number, number>();

    const dfs = (
      itemId: number
    ): number => {

      const cached =
        cache.get(itemId);

      if (cached != null) {
        return cached;
      }

      const item =
        items.find(i => i.id === itemId);

      if (!item) {
        return 0;
      }

      const duration =
        this.getItemDuration(
          itemId,
          execution
        );

      const children =
        items.filter(i =>
          i.requirements.some(
            r => r.id === itemId
          )
        );

      const maxChild =
        children.length
          ? Math.max(
            ...children.map(
              child => dfs(child.id)
            )
          )
          : 0;

      const total =
        duration + maxChild;

      cache.set(
        itemId,
        total
      );

      return total;
    };

    const roots =
      items.filter(
        item =>
          item.requirements.length === 0
      );

    if (!roots.length) {
      return 0;
    }

    return Math.max(
      ...roots.map(
        root => dfs(root.id)
      )
    );

  }

  private CalculateLimit(limit: number) {

    this.deadlineSec = limit;
    this.delaySec = limit + (limit * 0.5);
    this.criticalSec = this.delaySec + (limit * 0.5);

    let deadlineMin = Math.ceil(this.deadlineSec / 60);
    let delayMin = Math.ceil(this.delaySec / 60);
    let criticalMin = Math.ceil(this.criticalSec / 60);

    if (delayMin <= deadlineMin) {
      delayMin = deadlineMin + 1;
    }

    if (criticalMin <= delayMin) {
      criticalMin = delayMin + 1;
    }

    this.deadline =
      this.timer.parseSecondsToEstimatedTime(deadlineMin * 60);

    this.delay =
      this.timer.parseSecondsToEstimatedTime(delayMin * 60);

    this.critical =
      this.timer.parseSecondsToEstimatedTime(criticalMin * 60);

    // console.log('deadline', this.deadline);
    // console.log('delay', this.delay);
    // console.log('critical', this.critical);
  }




  private resolveGaugeBorderColor(elapsed: string): string {

    // console.log("elapsed", elapsed);
    // const value = this.parseElapsedHours(elapsed);
    const value = this.timer.parseEstimatedTimeToSeconds(elapsed);
    // console.log("value", value);



    if (value <= this.deadlineSec) return '#43A047';
    if (value <= this.delaySec) return '#F9A825';
    return '#E53935';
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

  private buildEchartsOption(item: string): EChartsOption {
    const value =
      this.timer.parseEstimatedTimeToSeconds(item) / 3600;

    return {
      series: [
        {
          type: 'gauge',
          center: [
           '48%', '80%'
          ],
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
          // Mexer aqui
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
          // Mexer aqui

          axisLabel: {
            distance: -25,
            formatter: (val: number) => {

              const tickSeconds = Math.round((val * 3600) + 0.001);
              //
              // console.log(
              //   'tick',
              //   val,
              //   'seconds',
              //   tickSeconds
              // );

              if (tickSeconds === this.deadlineSec) {
                return `{deadlineMark||} ${this.formatAxisRichLabel(
                  this.deadlineSec,
                  'deadline'
                )}`;
              }

              if (tickSeconds === this.delaySec) {
                return `{delayMark|╱ } ${this.formatAxisRichLabel(
                  this.delaySec,
                  'delay'
                )}`;
              }

              if (tickSeconds === this.criticalSec) {
                return `{criticalMark|—} ${this.formatAxisRichLabel(
                  this.criticalSec,
                  'critical'
                )}`;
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
                //76 quando for desktop e 72 quando for mobile? -11 quando for desktop e -11 quando for mobile
                padding:  this.isTablet ?
                  [67, -11, 0, -200]:
                  [76, -11, 0, -200]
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
                // -6 quando for desktop e -4 quando for mobile, 61 quando for desktop e 60 quando for mobile
                padding:  this.isTablet ?
                  [58, -2, 0, 0]:
                  [62, -6, 0, 0]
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

  onView(item: number): void {
    this.router.navigate(['/change-over-control/checklist/execucao', item]);
  }

  onViewOccurrences(): void {
    this.router.navigate(['/change-over-control/checklist/ocorrencias'], {
      queryParams: {
        woSap: this.checklist().woSap,
        smtLine: this.checklist().lineName,
        partNumber: this.checklist().partNumber
      }
    });
  }
}

