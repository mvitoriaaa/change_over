import {inject, Pipe, PipeTransform} from '@angular/core';
import {TranslateService} from '@ngx-translate/core';

@Pipe({
  name: 'resourceCategoryLabel',
  standalone: true,
  pure: false,
})
export class ResourceCategoryLabelPipe implements PipeTransform {
  private readonly translate = inject(TranslateService);

  transform(value: string | null | undefined): string {
    if (!value) return '';
    return this.translate.instant(`resourceCategory.${value}`);
  }
}
