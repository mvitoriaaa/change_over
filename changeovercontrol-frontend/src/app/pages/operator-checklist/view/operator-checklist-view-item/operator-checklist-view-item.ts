import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  HostListener,
  inject,
  input,
  InputSignal,
  OnInit,
  Signal,
  signal,
  WritableSignal
} from '@angular/core';
import {DatePipe} from '@angular/common';

import {MatDialog} from '@angular/material/dialog';
import {MatExpansionPanel, MatExpansionPanelHeader, MatExpansionPanelTitle} from '@angular/material/expansion';
import {MatIcon} from '@angular/material/icon';
import {TranslatePipe} from '@ngx-translate/core';
import {AppButtonComponent} from '../../../../components/app-button/app-button.component';
import {CustomProgressBar} from '../../../../components/custom-progress-bar/custom-progress-bar';
import {TaskIconPipe} from '../../../../shared/pipes/task-icon-pipe';
import {TimeToHourPipe} from '../../../../shared/pipes/time-to-hour-pipe';
import {ChecklistOccurrenceService} from '../../../../services/checklist/checklist-occurrence-service';
import {
  IChecklistOccurrenceResponse,
  IChecklistResult,
  IChecklistResultOperator
} from '../../../../models/checklist-execution';
import {TaskStatus} from '../../execution/operator-checklist-item/operator-checklist-item';
import {OperatorActionsHistory} from '../operator-actions-history/operator-actions-history';
import {RESPONSE_LABEL_KEYS_BY_VALUE} from '../checklist-response-labels';


import {DeviceService} from '../../../../services/device/device.service';
import {LayoutService} from '../../../../services/sidenav/sidenav.service';


interface IViewItemProgress {
  viewProgress: number;
  totalTime: string;
}

@Component({
  selector: 'app-operator-checklist-view-item',
  imports: [
    MatExpansionPanel,
    MatExpansionPanelHeader,
    MatExpansionPanelTitle,
    MatIcon,
    AppButtonComponent,
    CustomProgressBar,
    TaskIconPipe,
    TimeToHourPipe,
    DatePipe,
    TranslatePipe
  ],
  templateUrl: './operator-checklist-view-item.html',
  styleUrl: './operator-checklist-view-item.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperatorChecklistViewItem implements OnInit {
  public readonly result: InputSignal<IChecklistResult> = input.required();
  public readonly requirementsOkById: InputSignal<Map<number, boolean>> = input.required();

  private readonly _occurrenceService: ChecklistOccurrenceService = inject(ChecklistOccurrenceService);
  private readonly _dialog: MatDialog = inject(MatDialog);

  private readonly _itemOccurrences: WritableSignal<IChecklistOccurrenceResponse[]> = signal([]);

  public readonly occurrences: Signal<IChecklistOccurrenceResponse[]> = this._itemOccurrences.asReadonly();

  protected readonly status: Signal<TaskStatus> = computed(() => this.resolveStatus(this.result()));


  private deviceService = inject(DeviceService);
  private readonly layoutService = inject(LayoutService);

  isTablet = false;
  isPortrait = false;

  @HostListener('window:resize')
  onResize(): void {
    this.isTablet = this.deviceService.isTablet();
    this.isPortrait = this.deviceService.isPortrait();
  }


  constructor() {
    effect(() => {
      this.layoutService.menuCollapsed();
      this.isTablet = this.deviceService.isTablet();
      this.isPortrait = this.deviceService.isPortrait();
    });
  }

  protected readonly lastOperator: Signal<string> = computed(() => {
    const sortedOperators: IChecklistResultOperator[] = [...this.result().operators]
      .sort((operatorA, operatorB) => new Date(operatorB.time).getTime() - new Date(operatorA.time).getTime());
    return sortedOperators[0]?.operatorId ?? '000000';
  });

  protected readonly progress: Signal<IViewItemProgress> = computed(() => this.calculateProgress(this.result()));

  protected readonly progressBarColor: Signal<string> = computed(() => {
    const elapsedSeconds = this.getSecondsFromTime(this.progress().totalTime);
    const estimatedSeconds = this.getSecondsFromTime(this.result().checklistItem.activityTime);
    if (elapsedSeconds > estimatedSeconds) return '#C83901';
    if (this.status() === 'pending') return '#F57C00';
    if (this.status() === 'done') return '#388E3C';
    return 'var(--co-text-highlight)';
  });

  protected readonly responseLabelKey: Signal<string> = computed(() =>
    RESPONSE_LABEL_KEYS_BY_VALUE[this.result().value] ?? 'checklistView.item.noResponse'
  );

  public ngOnInit(): void {
    this.loadOccurrences();
    this.isTablet = this.deviceService.isTablet();
    this.isPortrait = this.deviceService.isPortrait();


  }

  public openActionsHistory(): void {
    this._dialog.open(OperatorActionsHistory, {
      panelClass: 'filter-modal-container',
      hasBackdrop: true,
      disableClose: true,
      data: {
        actions: this.result().operators,
        occurrences: this.occurrences(),
        itemPosition: this.result().checklistItem.position,
        itemDescription: this.result().checklistItem.description,
      },
    });
  }

  private loadOccurrences(): void {
    const checklistOperationResultId = this.result().id;

    if (!checklistOperationResultId) return;

    this._occurrenceService
      .getAllByChecklistOperationResultId(checklistOperationResultId)
      .then(page => {
        this._itemOccurrences.set(page.content);
      })
      .catch(() => {
        this._itemOccurrences.set([]);
      });
  }

  private resolveStatus(result: IChecklistResult): TaskStatus {
    if (result.startTime && result.endTime) return 'done';
    if (result.value === 'NAO') return 'pending';
    if (result.startTime) return 'doing';
    return 'todo';
  }

  private calculateProgress(result: IChecklistResult): IViewItemProgress {
    if (!result.startTime) {
      return {viewProgress: 0, totalTime: '00:00:00'} satisfies IViewItemProgress;
    }

    const startTime = new Date(result.startTime);
    const endTime = result.endTime ? new Date(result.endTime) : new Date();
    const elapsedMs = endTime.getTime() - startTime.getTime();

    const plannedDurationMs = this.getSecondsFromTime(result.checklistItem.activityTime) * 1000;
    // const realProgress = result.endTime || plannedDurationMs === 0
    //   ? 100
    //   : (elapsedMs / plannedDurationMs) * 100;
    const realProgress = (elapsedMs / plannedDurationMs) * 100;

    const totalTimeHours = Math.floor(elapsedMs / (1000 * 60 * 60));
    const totalTimeMinutes = Math.floor((elapsedMs % (1000 * 60 * 60)) / (1000 * 60));
    const totalTimeSeconds = Math.floor((elapsedMs % (1000 * 60)) / 1000);
    const totalTime = [
      totalTimeHours.toString().padStart(2, '0'),
      totalTimeMinutes.toString().padStart(2, '0'),
      totalTimeSeconds.toString().padStart(2, '0'),
    ].join(':');

    return {
      // viewProgress: Math.floor(Math.min(realProgress, 100)),
      viewProgress: Math.floor(realProgress),
      totalTime
    } satisfies IViewItemProgress;
  }

  private getSecondsFromTime(time: string): number {
    if (!time) return 0;
    const [hours, minutes, seconds] = time.split(':').map(Number);
    return hours * 3600 + minutes * 60 + (seconds || 0);
  }
}
