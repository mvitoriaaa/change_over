import {Component, computed, inject, input} from '@angular/core';
import {ChecklistTimeService} from '../../services/checklist/checklist-time-service';
import {ChecklistCardData} from '../../services/checklist/checklist-execution-service';
import {TranslatePipe} from '@ngx-translate/core';


@Component({
  selector: 'app-checklist-badge',
  imports: [
    TranslatePipe,
  ],
  templateUrl: './app-checklist-badge.html',
  styleUrl: './app-checklist-badge.scss',
})
export class AppChecklistBadge {
  readonly timer = inject(ChecklistTimeService);
  readonly checklist = input.required<ChecklistCardData>();
  readonly delayStyleClass = computed(() => {

    const elapsed =
      this.timer.parseEstimatedTimeToSeconds(
        this.timer.elapsedForGauge()
      );

    const estimated =
      this.timer.parseEstimatedTimeToSeconds(
        this.checklist().estimatedTime
      );

    if (elapsed <= estimated) {
      return 'deadline';
    }

    if (elapsed <= estimated * 1.5) {
      return 'delay';
    }

    return 'critical';

  });


  readonly hasDelay = computed(() => {
    const elapsed =
      this.timer.parseEstimatedTimeToSeconds(
        this.timer.elapsedForGauge()
      );

    const estimated =
      this.timer.parseEstimatedTimeToSeconds(
        this.checklist().estimatedTime
      );

    return elapsed > estimated;
  });


  readonly elapsedTimeLabel = computed(() => {
    const value = this.timer.elapsedForGauge();

    return value;
  });


  readonly delayTimeLabel = computed(() => {

    const elapsed =
      this.timer.parseEstimatedTimeToSeconds(
        this.timer.elapsedForGauge()
      );

    const estimated =
      this.timer.parseEstimatedTimeToSeconds(
        this.checklist().estimatedTime
      );

    const delay =
      Math.max(
        0,
        elapsed - estimated
      );

    return this.timer.parseSecondsToEstimatedTime(delay);

  });





}
