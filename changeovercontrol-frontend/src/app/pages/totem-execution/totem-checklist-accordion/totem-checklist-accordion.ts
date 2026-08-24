import {ChangeDetectionStrategy, ChangeDetectorRef, Component, effect, inject, input} from '@angular/core';
import {IChecklistExecution, IDepartmentProgress} from '../../../models/checklist-execution';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

@Component({
  selector: 'app-totem-checklist-accordion',
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './totem-checklist-accordion.html',
  styleUrl: './totem-checklist-accordion.scss',
})
export class TotemChecklistAccordion {

  readonly checklist = input.required<IChecklistExecution>();

  private readonly cdr = inject(ChangeDetectorRef);
  private readonly translate = inject(TranslateService);

  getDeptFullName(dept: string): string {
    const key = 'departments.' + dept;
    const translated = this.translate.instant(key);
    return translated !== key ? translated : dept;
  }

  public departmentProgress: IDepartmentProgress[] = [];
  public totalCompleted = 0;
  public totalItems = 0;
  public expanded = true;

  constructor() {
    effect(() => {
      const checklist = this.checklist();
      this.departmentProgress = this.getDepartmentProgress(checklist).sort((a, b) => {
        const aFinished = a.completed === a.total;
        const bFinished = b.completed === b.total;
        if (aFinished && !bFinished) return 1;
        if (!aFinished && bFinished) return -1;
        const statusDiff = this.getStatusPriority(b) - this.getStatusPriority(a);
        if (statusDiff !== 0) return statusDiff;
        const aPercent = a.total > 0 ? a.completed / a.total : 0;
        const bPercent = b.total > 0 ? b.completed / b.total : 0;
        if (aPercent !== bPercent) return aPercent - bPercent;
        return a.department.localeCompare(b.department);
      });
      this.totalCompleted = this.departmentProgress.reduce((acc, item) => acc + item.completed, 0);
      this.totalItems = this.departmentProgress.reduce((acc, item) => acc + item.total, 0);
      this.cdr.markForCheck();
    });
  }

  private getDepartmentProgress(checklist: IChecklistExecution): IDepartmentProgress[] {
    const departments = new Map<string, IDepartmentProgress>();
    const itemsMap = new Map(checklist.checklist.itensChecklist.map(item => [item.id, item]));

    checklist.results.forEach(result => {
      const item = itemsMap.get(result.checklistItem.id);
      if (!item?.department) return;

      const departmentName = item.department.name;
      if (!departments.has(departmentName)) {
        departments.set(departmentName, {department: departmentName, completed: 0, total: 0, percentage: 0});
      }

      const current = departments.get(departmentName)!;
      current.total++;

      const value = String(result.value ?? '').trim().toUpperCase();
      if (value === 'SIM' || value === 'YES' || value === 'TRUE' || value === 'NA') {
        current.completed++;
      }
    });

    departments.forEach(item => {
      item.percentage = item.total > 0 ? Math.round((item.completed / item.total) * 100) : 0;
    });

    return [...departments.values()];
  }

  public toggleAccordion(): void {
    this.expanded = !this.expanded;
  }

  public getStatusColor(item: IDepartmentProgress): string {
    if (item.completed === 0) return '#EA4335';
    if (item.completed < item.total) return '#FBBC05';
    return '#34A853';
  }

  private getStatusPriority(item: IDepartmentProgress): number {
    if (item.completed === 0) return 3;
    if (item.completed < item.total) return 2;
    return 1;
  }
}
