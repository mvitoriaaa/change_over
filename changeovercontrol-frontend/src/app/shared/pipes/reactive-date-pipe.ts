import {Pipe, PipeTransform} from '@angular/core';
import {DatePipe} from '@angular/common';

@Pipe({
  name: 'reactiveDate',
  pure: true,
})
export class ReactiveDatePipe implements PipeTransform {
  transform(
    value: Date | string | number | null,
    locale: string,
    format: string
  ): string | null {
    if (value == null) return null;
    return new DatePipe(locale).transform(value, format);
  }

}
