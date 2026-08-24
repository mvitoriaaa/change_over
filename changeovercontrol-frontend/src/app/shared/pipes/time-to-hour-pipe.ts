import {Pipe, PipeTransform} from '@angular/core';

@Pipe({
  name: 'timeToHour',
  standalone: true
})
export class TimeToHourPipe implements PipeTransform {

  transform(value: string, spaces?: boolean): string {
    if (!value) return '';
    const [hour, minute, sec] = value.split(':');
    const hourValue = parseInt(hour);
    const minuteValue = parseInt(minute);
    if (hourValue === 0 && minuteValue === 0) return `0${spaces?" ":""}min`;
    if (hourValue === 0) return `${parseInt(minute)}${spaces?" ":""}min`;
    return minuteValue > 0 ? `${hourValue}${spaces?" ":""}h${spaces?" ":""}${minuteValue}${spaces?" ":""}min` : `${hourValue}${spaces?" ":""}h`;
  }

}
