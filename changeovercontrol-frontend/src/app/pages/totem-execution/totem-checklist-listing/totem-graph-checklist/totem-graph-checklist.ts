import {ChangeDetectionStrategy, ChangeDetectorRef, Component, effect, inject, input} from '@angular/core';
import {IChecklistExecution, IDepartmentSummary} from '../../../../models/checklist-execution';
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'app-totem-graph-checklist',
  templateUrl: './totem-graph-checklist.html',
  styleUrl: './totem-graph-checklist.scss',
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class TotemGraphChecklist {

  readonly checklist = input<IChecklistExecution | null>(null);

  private readonly cdr = inject(ChangeDetectorRef);

  public departmentProgress: IDepartmentSummary[] = [];
  public topDepartments: IDepartmentSummary[] = [];
  public remainingDepartments = 0;
  public totalCompleted = 0;
  public totalItems = 0;

  constructor() {
    effect(() => {
      const checklist = this.checklist();
      if (!checklist) return;
      this.loadProgress();
    });
  }

  private getStatusPriority(item: IDepartmentSummary): number {
    if (item.percentage < 50) return 3;
    if (item.percentage < 80) return 2;
    return 1;
  }

  private loadProgress(): void {
    const checklist = this.checklist();
    if (!checklist) return;

    const departmentProgress = [...(checklist.departmentSummary ?? [])]
      .sort((a, b) => {
        const aFinished = a.percentage === 100;
        const bFinished = b.percentage === 100;

        if (aFinished && !bFinished) return 1;
        if (!aFinished && bFinished) return -1;
        if (a.percentage !== b.percentage) return a.percentage - b.percentage;

        const statusDiff = this.getStatusPriority(b) - this.getStatusPriority(a);
        if (statusDiff !== 0) return statusDiff;

        return a.department.localeCompare(b.department);
      });

    this.departmentProgress = departmentProgress;
    this.topDepartments = departmentProgress.slice(0, 5);
    this.remainingDepartments = Math.max(departmentProgress.length - 5, 0);
    this.totalCompleted = departmentProgress.reduce((acc, item) => acc + item.completed, 0);
    this.totalItems = departmentProgress.reduce((acc, item) => acc + item.total, 0);
    this.cdr.markForCheck();
  }
}
