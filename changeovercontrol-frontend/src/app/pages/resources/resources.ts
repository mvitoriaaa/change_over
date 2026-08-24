import {Component, computed, inject, OnDestroy, Signal, signal} from '@angular/core';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {combineLatest, Subject, takeUntil} from 'rxjs';
import {debounceTime, distinctUntilChanged, map, skip} from 'rxjs/operators';
import {MatDialog} from '@angular/material/dialog';
import {MatIconButton} from '@angular/material/button';
import {MatIcon} from '@angular/material/icon';
import {MatSlideToggle} from '@angular/material/slide-toggle';
import {MatTooltip} from '@angular/material/tooltip';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {AppTableComponent, TableColumn, TableData} from '../../components/app-table/app-table.component';
import {ActionButtons} from '../../components/app-table/app-table-directives';
import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppPageHeaderComponent} from '../../shared/components/app-page-header/app-page-header.component';
import {NotificationService} from '../../services/notification-service';
import {RecursoRequest, RecursoResponse, RecursoService} from '../../services/recurso-service';
import {AppModalRecurso, ModalRecursoData} from '../../components/app-modal-recurso/app-modal-recurso';

type ActiveTab = 'enabled' | 'disabled';

@Component({
  selector: 'app-resources',
  imports: [
    AppPageHeaderComponent,
    AppButtonComponent,
    AppTableComponent,
    ActionButtons,
    MatIcon,
    MatIconButton,
    MatSlideToggle,
    MatTooltip,
    TranslatePipe,
  ],
  templateUrl: './resources.html',
  styleUrl: './resources.scss',
})
export class Resources implements OnDestroy {
  private readonly recursoService = inject(RecursoService);
  private readonly toast = inject(NotificationService);
  private readonly translate = inject(TranslateService);
  private readonly dialog = inject(MatDialog);
  private readonly destroy$ = new Subject<void>();

  readonly breadcrumbs = signal<BreadcrumbItem[]>([
    {label: '', translateKey: 'recursos.breadcrumb.management'},
    {label: '', translateKey: 'recursos.breadcrumb.resources'},
  ]);

  readonly activeTab = signal<ActiveTab>('enabled');

  private readonly searchInput = signal('');
  readonly searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(700), distinctUntilChanged()),
    {initialValue: ''}
  );

  readonly recursos = signal<RecursoResponse[]>([]);
  readonly isLoading = signal(false);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(10);
  readonly totalElements = signal(0);

  protected readonly textNotFound: Signal<string> = toSignal(
    combineLatest([
      toObservable(this.searchTerm),
      toObservable(this.activeTab),
      this.translate.stream('table.notFound.noResults'),
      this.translate.stream('table.notFound.noRecursoEnabled'),
      this.translate.stream('table.notFound.noRecursoDisabled'),
    ]).pipe(
      map(([keyword, tab, noResults, noEnabled, noDisabled]) => {
        if (keyword && keyword.length > 0) return noResults;
        return tab === 'enabled' ? noEnabled : noDisabled;
      })
    ),
    {initialValue: ''}
  );

  private readonly langChange = toSignal(this.translate.onLangChange, {initialValue: null});

  readonly columns = toSignal(
    combineLatest([
      this.translate.stream('table.columns.name'),
      this.translate.stream('resourceCategory.label'),
      this.translate.stream('table.columns.createdAt'),
      this.translate.stream('table.columns.actions'),
    ]).pipe(
      map(([name, category, createdAt, actions]) => [
        {key: 'description', label: name, type: 'text', width: '35%'},
        {key: 'categoryLabel', label: category, type: 'text', width: '25%'},
        {key: 'createdAt', label: createdAt, type: 'date', width: '20%'},
        {key: 'actions', label: actions, type: 'action', width: '20%'},
      ] as TableColumn[])
    ),
    {initialValue: [] as TableColumn[]}
  );

  readonly tableData = computed<TableData[]>(() => {
    this.langChange();
    return this.recursos().map(r => ({
      ...r,
      categoryLabel: this.translate.instant(`resourceCategory.${r.category}`),
    }));
  });

  constructor() {
    toObservable(this.searchTerm)
      .pipe(skip(1), takeUntil(this.destroy$))
      .subscribe(() => {
        this.pageIndex.set(0);
        this.load();
      });
    this.load();
  }

  selectTab(tab: ActiveTab): void {
    if (this.activeTab() === tab) return;
    this.activeTab.set(tab);
    this.pageIndex.set(0);
    this.load();
  }

  onSearch(value: string): void {
    this.searchInput.set(value);
  }

  onPageChange(e: {pageIndex: number; pageSize: number}): void {
    this.pageIndex.set(e.pageIndex);
    this.pageSize.set(e.pageSize);
    this.load();
  }

  openCreateModal(): void {
    this.dialog.open(AppModalRecurso, {
      panelClass: 'medium-dialog',
      disableClose: true,
      data: {} satisfies ModalRecursoData,
    }).afterClosed().pipe(takeUntil(this.destroy$)).subscribe((result: RecursoRequest | undefined) => {
      if (!result) return;
      this.recursoService.create(result).pipe(takeUntil(this.destroy$)).subscribe({
        next: () => {
          this.toast.showSuccess(this.translate.instant('messages.success.recursoCreated'));
          this.load();
        },
        error: () => this.toast.showError(this.translate.instant('messages.error.saveRecursoFailed')),
      });
    });
  }

  openEditModal(row: TableData): void {
    this.dialog.open(AppModalRecurso, {
      panelClass: 'medium-dialog',
      disableClose: true,
      data: {id: row['id'], description: row['description'], category: row['category']} satisfies ModalRecursoData,
    }).afterClosed().pipe(takeUntil(this.destroy$)).subscribe((result: RecursoRequest | undefined) => {
      if (!result) return;
      this.recursoService.update(row['id'] as number, result).pipe(takeUntil(this.destroy$)).subscribe({
        next: () => {
          this.toast.showSuccess(this.translate.instant('messages.success.recursoUpdated'));
          this.load();
        },
        error: () => this.toast.showError(this.translate.instant('messages.error.saveRecursoFailed')),
      });
    });
  }

  onStatusToggle(row: TableData): void {
    const isEnabled = this.activeTab() === 'enabled';
    const id = row['id'] as number;

    this.recursos.update(list => list.map(r => r.id === id ? {...r, enable: !r.enable} : r));

    this.recursoService.toggle(id).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.toast.showSuccess(this.translate.instant(
          isEnabled ? 'messages.success.recursoDeactivated' : 'messages.success.recursoActivated'
        ));
        this.recursos.update(list => list.filter(r => r.id !== id));
        this.totalElements.update(n => n - 1);
      },
      error: () => {
        this.recursos.update(list => list.map(r => r.id === id ? {...r, enable: !r.enable} : r));
        this.toast.showError(this.translate.instant('messages.error.toggleRecursoFailed'));
      },
    });
  }

  private load(): void {
    this.isLoading.set(true);
    const term = this.searchTerm() ?? '';
    const page = this.pageIndex();
    const size = this.pageSize();

    const request$ = this.activeTab() === 'enabled'
      ? this.recursoService.getAtivos(term, page, size)
      : this.recursoService.getDesativados(term, page, size);

    request$.pipe(takeUntil(this.destroy$)).subscribe({
      next: (response) => {
        this.recursos.set(response.content);
        this.totalElements.set(response.totalElements);
        this.isLoading.set(false);
      },
      error: () => {
        this.toast.showError(this.translate.instant('messages.error.loadRecursosFailed'));
        this.isLoading.set(false);
      },
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }
}
