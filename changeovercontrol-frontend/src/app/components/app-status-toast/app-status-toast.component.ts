import {Component, computed, inject, input} from '@angular/core';
import {MatIconModule} from '@angular/material/icon';
import {NgClass} from '@angular/common';
import {Status} from '../../shared/enums/status';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

@Component({
  selector: 'app-status-toast',
  standalone: true,
  imports: [MatIconModule, NgClass, TranslatePipe],
  templateUrl: './app-status-toast.component.html',
  styleUrls: ['./app-status-toast.component.scss']
})
export class AppStatusToastComponent {
  status = input<Status>();
  delayTime = input<number>();

  private translate = inject(TranslateService);

  public viewModel = computed(() => {
    const currentStatus = this.status();
    const currentDelayTime = this.delayTime();

    switch (currentStatus) {
      case Status.IN_PROGRESS:
        return {
          text: Status.IN_PROGRESS,
          icon: 'play_circle',
          cssClass: 'in-progress'
        };
      case Status.INCOMING:
        return {
          text: Status.NO_STARTED,
          icon: 'circle',
          cssClass: 'no-stated'
        };
      case Status.COMPLETED:
        return {
          text: Status.COMPLETED,
          icon: 'verified',
          cssClass: 'completed'
        };
      case Status.CANCELLED:
        return {
          text: Status.CANCELLED,
          icon: 'close',
          cssClass: 'cancelled'
        };
      case Status.REJECTED:
        return {
          text: Status.REJECTED,
          icon: 'thumb_down',
          cssClass: 'rejected'
        };
      case Status.FINISHED:
        return {
          text: this.getFinishedTextClass(currentDelayTime),
          icon: 'verified',
          cssClass: this.getFinishedCssClass(currentDelayTime)
        };
      case Status.NO_STARTED:
        return {
          text: Status.NO_STARTED,
          icon: 'circle',
          cssClass: 'no-stated'
        };
      case Status.LATE:
        return {
          text: Status.LATE,
          icon: 'alarm',
          cssClass: 'late'
        }
      case Status.PARTIAL_DELIVERY:
        return {
          text: Status.PARTIAL_DELIVERY,
          icon: 'progress_activity',
          cssClass: 'partial-delivery'
        };
      default:
        return {
          text: Status.DEFAULT,
          icon: 'help',
          cssClass: 'default'
        };
    }
  });

  private getFinishedCssClass(delayTime?: number): string {
    if (delayTime === undefined || delayTime === null) {
      return 'completed';
    }
    const delayInHours = delayTime / 60;
    if (delayInHours > 2) {
      return 'finished-delayed-red';
    } else if (delayInHours > 0) {
      return 'finished-delayed-yellow';
    } else {
      return 'completed';
    }
  }

  private getFinishedTextClass(delayTime?: number): string {
    if (delayTime === undefined || delayTime === null) {
      return 'COMPLETED';
    }
    const delayInHours = delayTime / 60;
    if (delayInHours > 2) {
      return 'FINISHED_DELAYED'
    } else if (delayInHours > 0) {
      return 'FINISHED_DELAYED';
    } else {
      return 'COMPLETED';
    }
  }

}
