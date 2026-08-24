import {Pipe, PipeTransform} from '@angular/core';
import {TaskStatus} from '../../pages/operator-checklist/execution/operator-checklist-item/operator-checklist-item';

@Pipe({
  name: 'taskIcon',
  standalone: true
})
export class TaskIconPipe implements PipeTransform {

  transform(value: TaskStatus, isAction?: boolean): string {
    switch (value) {
      case "doing":
        return "manufacturing"
      case "pending":
        if (isAction) {
          return "manufacturing"
        }
        return "exclamation";
      case "done":
        return "check";
      default:
        return "play_arrow"
    }
  }

}
