import {inject, Injectable} from '@angular/core';
import {MatPaginatorIntl} from '@angular/material/paginator';
import {TranslateService} from '@ngx-translate/core';
import {LangService} from './lang-service';

@Injectable()
export class CustomPaginatorIntlService extends MatPaginatorIntl {
    private translate = inject(TranslateService);
    private langService = inject(LangService);

    constructor() {
      super();
      this.updateLabels();

      this.langService.language$.subscribe(() => {
        this.updateLabels();
        this.changes.next();
      });


      this.translate.onLangChange.subscribe(() => {
        this.updateLabels();
        this.changes.next();
      })
    }
  private updateLabels(): void {
    this.itemsPerPageLabel = this.translate.instant('paginator.itemsPerPage');
    this.nextPageLabel = this.translate.instant('paginator.nextPage');
    this.previousPageLabel = this.translate.instant('paginator.previousPage');
    this.firstPageLabel = this.translate.instant('paginator.firstPage');
    this.lastPageLabel = this.translate.instant('paginator.lastPage');

    this.getRangeLabel = (page: number, pageSize: number, length: number): string => {
      if (length === 0) {
        return this.translate.instant('paginator.noItems');
      }

      const startIndex = page * pageSize;
      const endIndex = startIndex < length ?
        Math.min(startIndex + pageSize, length) :
        startIndex + pageSize;

      return this.translate.instant('paginator.rangeLabel', {
        startIndex: startIndex + 1,
        endIndex,
        length
      });
    };
  }

}
