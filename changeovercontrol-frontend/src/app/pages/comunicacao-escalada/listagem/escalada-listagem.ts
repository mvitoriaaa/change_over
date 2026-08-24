import {ChangeDetectionStrategy, Component, inject, OnDestroy, signal} from '@angular/core';
import {ActivatedRoute, RouterLink} from '@angular/router';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {debounceTime, distinctUntilChanged, Subject, takeUntil} from 'rxjs';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {MatTooltipModule} from '@angular/material/tooltip';

import {
  AppBreadcrumbComponent,
  BreadcrumbItem
} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../components/app-tittle/app-title.component';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {AppSearchbarComponent} from '../../../components/app-searchbar/app-searchbar.component';
import {FlowConfig} from '../flow-config';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {ListagemAtivados} from './tabs/listagem-ativados/listagem-ativados';
import {ListagemDesativados} from './tabs/listagem-desativados/listagem-desativados';

@Component({
  selector: 'app-flow-listagem',
  standalone: true,
  imports: [
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppButtonComponent,
    AppSearchbarComponent,
    RouterLink,
    MatIconModule,
    MatButtonModule,
    MatTooltipModule,
    TranslatePipe,
    ListagemAtivados,
    ListagemDesativados,
  ],
  templateUrl: './escalada-listagem.html',
  styleUrl: './escalada-listagem.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlowListagem implements OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly translate = inject(TranslateService);
  private readonly destroy$ = new Subject<void>();

  readonly searchPlaceholder = toSignal(
    this.translate.stream('flow.searchPlaceholder'),
    {initialValue: this.translate.instant('flow.searchPlaceholder')}
  );

  config: FlowConfig = this.route.snapshot.data['flowConfig'];
  breadcrumbs = signal<BreadcrumbItem[]>(this.config.listBreadcrumbs as BreadcrumbItem[]);
  isLoading = signal(false);
  activeTab = signal<string>('enabled');

  private readonly searchInput = signal('');
  readonly searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(700), distinctUntilChanged()),
    {initialValue: ''}
  );

  constructor() {
    toObservable(this.searchTerm)
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => {
      });
  }

  onSearch(value: string): void {
    this.searchInput.set(value);
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  selectTab(tab: string) {
    this.activeTab.set(tab);
  }
}
