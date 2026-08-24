import {ChangeDetectionStrategy, Component, computed, inject, signal, WritableSignal} from '@angular/core';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

import {AppBreadcrumbComponent, BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../components/app-tittle/app-title.component';
import {DashboardChangeoverHome} from './dashboard-changeover/dashboard-changeover-home/dashboard-changeover-home';
import {Analytics} from '../analytics/analytics';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [AppBreadcrumbComponent, AppTitleComponent, DashboardChangeoverHome, TranslatePipe, Analytics],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Dashboard {
  private readonly translate: TranslateService = inject(TranslateService);

  protected tabIndex: WritableSignal<0|1> = signal(0);

  protected breadcrumbs = computed<BreadcrumbItem[]>(() => {
    return [
      { label: '', translateKey: 'breadcrumb.home' },
      {
        label: '',
        translateKey:
          this.tabIndex() === 0
            ? 'dashboard.breadcrumb'
            : 'dashboard.analytics'
      }
    ];
  });

}
