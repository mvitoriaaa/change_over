import {Pipe, PipeTransform} from '@angular/core';
import {TranslateService} from '@ngx-translate/core';

@Pipe({
  name: 'statusFormat',
  standalone: true,
  pure: false
})
export class StatusFormatPipe implements PipeTransform {

  constructor(private translateService: TranslateService) {}

  transform(value: string | null | undefined): string {
    if (!value) return '-';

    const normalizedValue = value.toUpperCase();

    const statusTranslationMap: Record<string, string> = {
      'APPROVED': 'status.APPROVED',
      'PENDING': 'status.PENDING',
      'REJECT': 'status.REJECTED',
      'REJECTED': 'status.REJECTED',
      'IN_PROGRESS': 'status.IN_PROGRESS',
      'COMPLETED': 'status.COMPLETED',
      'CANCELLED': 'status.CANCELLED',
      'DRAFT': 'status.DRAFT'
    };

    const translationKey = statusTranslationMap[normalizedValue];

    if (translationKey) {
      return this.translateService.instant(translationKey);
    }

    return value;
  }
}
