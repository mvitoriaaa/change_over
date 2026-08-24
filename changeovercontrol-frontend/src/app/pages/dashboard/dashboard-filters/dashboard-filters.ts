import {ChangeDetectionStrategy, Component, computed, inject, input, OnInit, output} from '@angular/core';
import {FormControl, FormGroup, ReactiveFormsModule} from '@angular/forms';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {MatIcon} from '@angular/material/icon';
import {GenericDropdownComponent} from '../../../shared/filter/generic-dropdown/generic-dropdown';
import {DashboardPeriod} from '../../../services/dashboard.service';
import {toSignal} from '@angular/core/rxjs-interop';
import {interval} from 'rxjs';

export interface DashboardFilterState {
  period: DashboardPeriod;
  smtLines: string[];
  partNumbers: string[];
}

interface DropdownItem {
  label: string;
  value: string;
}

@Component({
  selector: 'app-dashboard-filters',
  standalone: true,
  imports: [ReactiveFormsModule, TranslatePipe, MatIcon, GenericDropdownComponent],
  templateUrl: './dashboard-filters.html',
  styleUrl: './dashboard-filters.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DashboardFilters implements OnInit {
  smtLineOptions = input<string[]>([]);
  partNumberOptions = input<string[]>([]);
  lastUpdated = input<Date | null>(null);

  filtersChange = output<DashboardFilterState>();
  refreshClick = output<void>();

  private readonly translate = inject(TranslateService);
  private readonly minuteTick = toSignal(interval(10_000), {initialValue: 0});
  private readonly langChange = toSignal(this.translate.onLangChange, {initialValue: null});

  protected readonly smtLineItems = computed<DropdownItem[]>(() =>
    this.smtLineOptions().map(s => ({label: s, value: s}))
  );

  protected readonly partNumberItems = computed<DropdownItem[]>(() =>
    this.partNumberOptions().map(s => ({label: s, value: s}))
  );

  protected readonly refreshLabel = computed<string>(() => {
    this.minuteTick();
    this.langChange();
    const d = this.lastUpdated();
    if (!d) return this.translate.instant('dashboard.filters.refresh');
    const elapsed = Math.floor((Date.now() - d.getTime()) / 1_000);
    if (elapsed < 30) return this.translate.instant('dashboard.filters.justUpdated');
    if (elapsed < 60) return this.translate.instant('dashboard.filters.updatedAgoSeconds', {seconds: 30});
    const mins = Math.floor(elapsed / 60);
    return this.translate.instant('dashboard.filters.updatedAgo', {minutes: mins});
  });

  protected readonly periodOptions = computed<DropdownItem[]>(() => {
    this.langChange();
    const t = (k: string) => this.translate.instant(`dashboard.filters.periodOptions.${k}`);
    return [
      {value: '7d', label: t('7d')},
      {value: '30d', label: t('30d')},
      {value: '6m', label: t('6m')},
      {value: '1y', label: t('1y')},
    ];
  });

  protected readonly form = new FormGroup({
    period: new FormControl<DashboardPeriod>('6m', {nonNullable: true}),
    smtLines: new FormControl<string[]>([], {nonNullable: true}),
    partNumbers: new FormControl<string[]>([], {nonNullable: true}),
  });

  ngOnInit(): void {
    this.form.valueChanges.subscribe(() => {
      const v = this.form.getRawValue();
      this.filtersChange.emit({
        period: v.period as DashboardPeriod,
        smtLines: v.smtLines,
        partNumbers: v.partNumbers,
      });
    });
  }
}
