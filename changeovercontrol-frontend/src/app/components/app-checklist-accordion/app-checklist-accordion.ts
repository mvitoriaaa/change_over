import {ChangeDetectionStrategy, ChangeDetectorRef, Component, effect, inject, input} from '@angular/core';

import {IChecklistExecution, IDepartmentSummary} from '../../models/checklist-execution';

import {TranslatePipe, TranslateService} from '@ngx-translate/core';

@Component({
  selector: 'app-checklist-accordion',
  imports: [
    TranslatePipe
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './app-checklist-accordion.html',
  styleUrl: './app-checklist-accordion.scss',
})
export class AppChecklistAccordion {

  readonly checklist =
    input.required<IChecklistExecution>();

  private readonly cdr =
    inject(ChangeDetectorRef);

  private readonly translate =
    inject(TranslateService);

  getDeptFullName(dept: string): string {
    const key = 'departments.' + dept;
    const translated = this.translate.instant(key);
    return translated !== key ? translated : dept;
  }

  public departmentProgress: IDepartmentSummary[] = [];
  public totalCompleted = 0;

  public totalItems = 0;

  public isLoading = false;

  public expanded = true;

  constructor() {

    effect(() => {
      this.loadProgress();

    });

  }

  private getStatusPriority(
    item: IDepartmentSummary
    ): number {

    if (item.completed === 0) {
      return 3;
    }

    if (item.completed < item.total) {
      return 2;
    }

    return 1;

  }

  private loadProgress(): void {

    this.isLoading = true;

    try {

      const checklist = this.checklist();

      this.departmentProgress =
        [...(checklist.departmentSummary ?? [])]
          .sort((a, b) => {

            const aFinished =
              a.completed === a.total;

            const bFinished =
              b.completed === b.total;

            if (aFinished && !bFinished) {
              return 1;
            }

            if (!aFinished && bFinished) {
              return -1;
            }

            const statusDiff =
              this.getStatusPriority(b) -
              this.getStatusPriority(a);

            if (statusDiff !== 0) {
              return statusDiff;
            }

            if (a.percentage !== b.percentage) {
              return a.percentage - b.percentage;
            }

            return a.department.localeCompare(
              b.department
            );

          });

      this.totalCompleted =
        this.departmentProgress.reduce(
          (acc, item) => acc + item.completed,
          0
        );

      this.totalItems =
        this.departmentProgress.reduce(
          (acc, item) => acc + item.total,
          0
        );

    } finally {

      this.isLoading = false;
      this.cdr.markForCheck();

    }

  }


  public toggleAccordion(): void {
    this.expanded = !this.expanded;
  }

  public getStatusColor(
    item: IDepartmentSummary
  ): string {

    if (item.completed === 0) {
      return '#EA4335';
    }

    if (item.completed < item.total) {
      return '#FBBC05';
    }

    return '#34A853';

  }

}
