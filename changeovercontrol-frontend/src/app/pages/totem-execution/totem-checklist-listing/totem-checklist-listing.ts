import {Component, inject, OnDestroy, signal} from '@angular/core';
import {AppPageHeaderComponent} from '../../../shared/components/app-page-header/app-page-header.component';
import {BreadcrumbItem} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {TotemCurrentTab} from './totem-current-tab/totem-current-tab';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {Observable, of, Subscription} from 'rxjs';
import {catchError, map, shareReplay, takeUntil} from 'rxjs/operators';
import {AppChecklistLegend} from '../../../components/app-checklist-legend/app-checklist-legend';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {AppLanguageButton} from '../../../components/app-language-button/app-language-button';
import {
  AppFilterModalComponent,
  FilterPayload,
  SmtLine
} from '../../../components/app-filter-modal/app-filter-modal.component';
import {MatDialog} from '@angular/material/dialog';
import {Router} from '@angular/router';
import {LangService} from '../../../services/lang-service';
import {TotemPublicService} from '../../../services/checklist/totem-public.service';

@Component({
  selector: 'app-totem-checklist-listing',
  imports: [
    AppPageHeaderComponent,
    TotemCurrentTab,
    TranslatePipe,
    AppChecklistLegend,
    AppButtonComponent,
    AppLanguageButton,

  ],
  templateUrl: './totem-checklist-listing.html',
  styleUrl: './totem-checklist-listing.scss',
})
export class TotemChecklistListing implements OnDestroy {
  private readonly translate = inject(TranslateService);
  private readonly langService = inject(LangService);
  private readonly totemPublicService = inject(TotemPublicService);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private langSub: Subscription;

  breadcrumbs = signal<BreadcrumbItem[]>(this.buildBreadcrumbs());
  searchTerm = signal('');
  currentAppliedFilters = signal<FilterPayload | null>(null);
  partNumberOptions = signal<string[]>([]);
  smtLines = signal<SmtLine[]>([]);
  activeFilters = signal<FilterPayload>({});

  private readonly partNumbers$: Observable<string[]> =
    this.totemPublicService.getPartNumbers().pipe(
      map((data: any[]) => data.map((item: any) => item.partNumber || item.code || item.name || item.number || String(item))),
      catchError(() => of([] as string[])),
      shareReplay(1)
    );

  private readonly smtLines$: Observable<SmtLine[]> =
    this.totemPublicService.getSmtLines().pipe(
      map((data: any[]) => data.map((item: any, index: number) => ({
        id: (index + 1).toString(),
        name: item.smtLine || item.line || item.name || item.code || `SMT-${index + 1}`,
        completed: false
      }))),
      catchError(() => of([] as SmtLine[])),
      shareReplay(1)
    );

  constructor() {
    document.body.classList.add('totem-route');
    this.langService.loadSavedLanguage();
    this.langSub = this.translate.onLangChange.subscribe(() => {
      this.breadcrumbs.set(this.buildBreadcrumbs());
    });

    this.partNumbers$.subscribe(pns => this.partNumberOptions.set(pns));
    this.smtLines$.subscribe(sls => this.smtLines.set(sls));
  }

  private buildBreadcrumbs(): BreadcrumbItem[] {
    return [
      {label: this.translate.instant('breadcrumb.checklist')},
      {label: this.translate.instant('breadcrumb.operator')}
    ];
  }

  onLoginClick(): void {
    this.router.navigate(['/login'], { state: { fromTotem: true } });
  }

  onSearchChange(term: string): void {
    this.searchTerm.set(term);
  }

  hasActiveFilters(): boolean {
    const filters = this.activeFilters();
    return Object.values(filters).some(value => {
      if (Array.isArray(value)) return value.length > 0;
      if (typeof value === 'object' && value !== null) return Object.values(value).some(v => v !== null);
      return value !== null && value !== undefined;
    });
  }

  openFilterModal(): void {
    const dialogRef = this.dialog.open(AppFilterModalComponent, {
      panelClass: 'filter-modal-container',
      hasBackdrop: true,
      disableClose: true,
      data: {
        viewType: false,
        viewPriority: false,
        statusList: [],
        viewStatus: false,
        partNumbers: this.partNumberOptions(),
        smtLines: this.smtLines(),
        currentFilters: this.currentAppliedFilters()
      }
    });

    this.partNumbers$.pipe(takeUntil(dialogRef.afterClosed())).subscribe(partNumbers => {
      dialogRef.componentInstance?.partNumberOptions.set(partNumbers);
    });

    this.smtLines$.pipe(takeUntil(dialogRef.afterClosed())).subscribe(smtLines => {
      dialogRef.componentInstance?.smtLines.set(smtLines);
    });

    dialogRef.afterOpened().subscribe(() => {
      dialogRef.backdropClick().subscribe(() => {
        const instance = dialogRef.componentInstance;
        if (instance && !instance.isClosing) {
          instance.afterCloseFilter();
        }
      });
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result?.wofilters) {
        this.currentAppliedFilters.set(result.wofilters);
        this.activeFilters.set({
          partNumbers: result.wofilters.partNumbers || [],
          smtLines: result.wofilters.smtLines || [],
        });
      } else if (result === null) {
        this.currentAppliedFilters.set(null);
        this.activeFilters.set({});
      }
    });
  }

  ngOnDestroy() {
    document.body.classList.remove('totem-route');
    this.langSub.unsubscribe();
  }
}
