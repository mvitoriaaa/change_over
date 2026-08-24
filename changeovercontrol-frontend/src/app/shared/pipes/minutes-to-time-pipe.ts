import {Pipe, PipeTransform} from '@angular/core';

@Pipe({
  name: 'minutesToTime'
})
export class MinutesToTimePipe implements PipeTransform {
  transform(totalMinutes: number): string {
    if (totalMinutes == null || isNaN(totalMinutes)) return '--:--';

    const hours = Math.floor(totalMinutes / 60);
    const minutes = totalMinutes % 60;

    const hh = String(hours).padStart(2, '0');
    const mm = String(minutes).padStart(2, '0');

    return `${hh}h e ${mm}min`;
  }
}
