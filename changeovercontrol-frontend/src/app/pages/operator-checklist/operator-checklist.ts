import {Component, HostListener, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {AppPageHeaderComponent} from '../../shared/components/app-page-header/app-page-header.component';
import {BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {CurrentTabComponent} from './tabs/current-tab/current-tab';
import {NextTab} from './tabs/next-tab/next-tab';
import {HistoryTab} from './tabs/history-tab/history-tab';
import {
  AppFilterModalComponent,
  FilterPayload,
  SmtLine
} from '../../components/app-filter-modal/app-filter-modal.component';
import {MatDialog} from '@angular/material/dialog';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {Observable, of, Subscription} from 'rxjs';
import {catchError, map, shareReplay, takeUntil} from 'rxjs/operators';
import {OperatorChecklistService} from '../../services/checklist/operator-checklist-service';
import {AppChecklistLegend} from '../../components/app-checklist-legend/app-checklist-legend';

import {DeviceService} from '../../services/device/device.service';


@Component({
  selector: 'app-operator-checklist',
  imports: [
    AppPageHeaderComponent,
    AppButtonComponent,
    CurrentTabComponent,
    NextTab,
    HistoryTab,
    TranslatePipe,
    AppChecklistLegend
  ],
  templateUrl: './operator-checklist.html',
  styleUrl: './operator-checklist.scss',
})
export class OperatorChecklist implements OnDestroy, OnInit {
  private readonly translate = inject(TranslateService);
  private readonly operatorChecklistService = inject(OperatorChecklistService);
  private readonly dialog = inject(MatDialog);
  private langSub: Subscription;


  isTablet = false;
  isPortrait = false;


  breadcrumbs = signal<BreadcrumbItem[]>(this.buildBreadcrumbs());

  activeTab = signal<string>('current');
  dadosParaFilho = signal('');
  currentAppliedFilters = signal<FilterPayload | null>(null);
  partNumberOptions = signal<string[]>([]);
  smtLines = signal<SmtLine[]>([]);
  activeFilters = signal({});
  private deviceService = inject(DeviceService);


  ngOnInit() {
    this.isTablet = this.deviceService.isTablet();
    this.isPortrait = this.deviceService.isPortrait();
  }

  private readonly orientationTrigger = signal(0);

  @HostListener('window:resize')
  onResize(): void {

    this.isTablet = this.deviceService.isTablet();
    this.isPortrait = this.deviceService.isPortrait();

    this.orientationTrigger.update(v => v + 1);
  }

  // Observables compartilhados com shareReplay(1): uma única requisição HTTP,
  // qualquer subscriber posterior recebe o valor cacheado imediatamente.
  private readonly partNumbers$: Observable<string[]> =
    this.operatorChecklistService.getPartNumbers().pipe(
      map((data: any[]) => this.mapPartNumbers(data)),
      catchError(() => of([] as string[])),
      shareReplay(1)
    );

  private readonly smtLines$: Observable<SmtLine[]> =
    this.operatorChecklistService.getSmtLines().pipe(
      map((data: any[]) => this.mapSmtLines(data)),
      catchError(() => of([] as SmtLine[])),
      shareReplay(1)
    );

  constructor() {
    this.langSub = this.translate.onLangChange.subscribe(() => {
      this.breadcrumbs.set(this.buildBreadcrumbs());
    });

    // Prefetch: dispara as requisições e popula os signals do pai.
    this.partNumbers$.subscribe(pns => this.partNumberOptions.set(pns));
    this.smtLines$.subscribe(sls => this.smtLines.set(sls));
  }

  private mapPartNumbers(data: any[]): string[] {
    return data.map(item =>
      item.partNumber || item.code || item.name || item.number || String(item)
    );
  }

  private mapSmtLines(data: any[]): SmtLine[] {
    return data.map((item, index) => ({
      id: (index + 1).toString(),
      name: item.smtLine || item.line || item.name || item.code || `SMT-${index + 1}`,
      completed: false
    }));
  }

  private buildBreadcrumbs(): BreadcrumbItem[] {
    return [
      {label: this.translate.instant('breadcrumb.checklist')},
      {label: this.translate.instant('breadcrumb.operator')}
    ];
  }

  ngOnDestroy() {
    this.langSub.unsubscribe();
  }

  onChildDataLoaded(data: { partNumbers: string[]; smtLines: SmtLine[] }) {
    if (data.partNumbers.length > 0) {
      this.partNumberOptions.set(data.partNumbers);
    }
    if (data.smtLines.length > 0) {
      this.smtLines.set(data.smtLines);
    }
  }

  onSearchChange($event: string) {
    this.dadosParaFilho.set($event);
  }

  hasActiveFilters() {
    const filters = this.activeFilters();
    return Object.values(filters).some(value => {
      if (Array.isArray(value)) return value.length > 0;
      if (typeof value === 'object' && value !== null) return Object.values(value).some(v => v !== null);
      return value !== null;
    });
  }

  openFilterModal() {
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

    // Atualiza o dialog se os dados chegarem depois que ele abriu.
    // shareReplay(1) garante que não há nova requisição HTTP — apenas replaya o resultado.
    // takeUntil cancela a subscription automaticamente quando o dialog fechar.
    this.partNumbers$.pipe(takeUntil(dialogRef.afterClosed())).subscribe(partNumbers => {
      dialogRef.componentInstance?.partNumberOptions.set(partNumbers);
    });

    this.smtLines$.pipe(takeUntil(dialogRef.afterClosed())).subscribe(smtLines => {
      dialogRef.componentInstance?.smtLines.set(smtLines);
    });

    dialogRef.afterOpened().subscribe(() => {
      const componentInstance = dialogRef.componentInstance;

      dialogRef.backdropClick().subscribe(() => {
        if (componentInstance && !componentInstance.isClosing) {
          componentInstance.afterCloseFilter();
        }
      });
    });

    dialogRef.afterClosed().subscribe(result => {
      if (result?.wofilters) {
        this.currentAppliedFilters.set(result.wofilters);
        this.activeFilters.set({
          priorities: result.wofilters.priorities || [],
          partNumbers: result.wofilters.partNumbers || [],
          smtLines: result.wofilters.smtLines || [],
          statuses: result.wofilters.statuses || [],
          startDate: result.wofilters.startDate,
          endDate: result.wofilters.endDate,
        });
      } else if (result === null) {
        this.currentAppliedFilters.set(null);
        this.activeFilters.set({});
      }
    });
  }

  selectTab(tab: string) {
    this.activeTab.set(tab);
  }
}
