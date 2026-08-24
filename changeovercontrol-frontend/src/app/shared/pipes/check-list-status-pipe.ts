import {Pipe, PipeTransform} from '@angular/core';

@Pipe({
  name: 'checkListStatus',
  standalone: true
})
export class CheckListStatusPipe implements PipeTransform {

  transform(value: string): string {
    if (value === 'Montagem Finalizada') {
      return 'completed';
    }
    if (value === 'Em Andamento') {
      return 'in-progress';
    }
    return 'default';
  }
}
