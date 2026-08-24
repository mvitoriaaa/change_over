import {ChangeDetectionStrategy, Component, computed, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {DatePipe, Location} from '@angular/common';
import {ActivatedRoute} from '@angular/router';
import {FormControl, FormGroup, ReactiveFormsModule} from '@angular/forms';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {MatIconModule} from '@angular/material/icon';
import {MatMenuModule} from '@angular/material/menu';
import {MatButtonModule} from '@angular/material/button';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {takeUntilDestroyed, toSignal} from '@angular/core/rxjs-interop';
import {Subject, Subscription} from 'rxjs';
import {debounceTime} from 'rxjs/operators';

import {
  AppBreadcrumbComponent,
  BreadcrumbItem
} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../components/app-tittle/app-title.component';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {GenericDropdownComponent} from '../../../shared/filter/generic-dropdown/generic-dropdown';
import {NotificationService} from '../../../services/notification-service';
import {WebsocketService} from '../../../shared/websocket/services/websocket.service';
import {WebsocketTopics} from '../../../shared/websocket/enums/websocket-topics';
import {
  ChecklistOccurrenceLiveFilterOptions,
  ChecklistOccurrenceLiveFilters,
  ChecklistOccurrenceLiveGroupBy,
  ChecklistOccurrenceLiveSection,
  ChecklistOccurrenceLiveService,
} from '../../../services/checklist-occurrence-live.service';
import {IChecklistOccurrenceResponse} from '../../../models/checklist-execution';

@Component({
  selector: 'app-checklist-occurrences',
  standalone: true,
  imports: [
    DatePipe,
    ReactiveFormsModule,
    MatProgressBarModule,
    MatIconModule,
    MatMenuModule,
    MatButtonModule,
    TranslatePipe,
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppButtonComponent,
    GenericDropdownComponent,
  ],
  templateUrl: './checklist-occurrences.html',
  styleUrl: './checklist-occurrences.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChecklistOccurrencesComponent implements OnInit, OnDestroy {
  private readonly service = inject(ChecklistOccurrenceLiveService);
  private readonly toast = inject(NotificationService);
  private readonly _translate = inject(TranslateService);
  private readonly _route = inject(ActivatedRoute);
  private readonly _location = inject(Location);
  private readonly _langChange = toSignal(this._translate.onLangChange);
  private readonly _websocket = inject(WebsocketService);

  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED,
    WebsocketTopics.CHECKLIST_OPERATION_STARTED,
    WebsocketTopics.CHECKLIST_OPERATION_ENDED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED,
  ];
  private readonly _subscriptions = new Subscription();

  readonly breadcrumbs = signal<BreadcrumbItem[]>([
    { label: '', translateKey: 'sidenav.checklist' },
    { label: '', translateKey: 'sidenav.checklistOccurrences' },
  ]);

  readonly pageTitle = computed(() => {
    this._langChange();
    return this._translate.instant('checklistOccurrences.title');
  });

  readonly dtFormat = computed(() => {
    this._langChange();
    return this._translate.instant('checklistOccurrences.dtFormat');
  });

  // ── Filter options ──────────────────────────────────────────────────────
  filterOptions = signal<ChecklistOccurrenceLiveFilterOptions>({ woSapNumbers: [], smtLines: [], partNumbers: [] });
  readonly woSapItems = computed(() => this.filterOptions().woSapNumbers.map(v => ({ value: v })));
  readonly smtLineItems = computed(() => this.filterOptions().smtLines.map(v => ({ value: v })));
  readonly partNumberItems = computed(() => this.filterOptions().partNumbers.map(v => ({ value: v })));

  filterForm = new FormGroup({
    woSapNumbers: new FormControl<string[]>([], { nonNullable: true }),
    smtLines: new FormControl<string[]>([], { nonNullable: true }),
    partNumbers: new FormControl<string[]>([], { nonNullable: true }),
  });

  groupByControl = new FormControl<ChecklistOccurrenceLiveGroupBy>('DEPARTMENT', { nonNullable: true });

  /** Ordenação client-side da coluna "Tipo" — não recarrega dados, só reordena o que já está na tela. */
  techniqueSortDirection = signal<'asc' | 'desc' | null>(null);

  // ── Data signals ────────────────────────────────────────────────────────
  sections = signal<ChecklistOccurrenceLiveSection[]>([]);
  isLoading = signal(false);

  /** true = mudança explícita do usuário (mostra a barra de loading); false = atualização
   *  em segundo plano via WebSocket (recarrega os dados sem piscar a barra de loading). */
  private readonly _reload$ = new Subject<boolean>();

  private readonly _filterChangeSub = this.filterForm.valueChanges.pipe(
    takeUntilDestroyed(),
  ).subscribe(() => this._reload$.next(true));

  private readonly _groupByChangeSub = this.groupByControl.valueChanges.pipe(
    takeUntilDestroyed(),
  ).subscribe(() => this._reload$.next(true));

  private readonly _reloadSub = this._reload$.pipe(
    debounceTime(400),
    takeUntilDestroyed(),
  ).subscribe(showLoading => this.loadAll(showLoading));

  ngOnInit(): void {
    const params = this._route.snapshot.queryParamMap;
    const woSapParam = params.get('woSap');
    const smtLineParam = params.get('smtLine');
    const partNumberParam = params.get('partNumber');
    if (woSapParam || smtLineParam || partNumberParam) {
      this.filterForm.patchValue({
        woSapNumbers: woSapParam ? [woSapParam] : [],
        smtLines: smtLineParam ? [smtLineParam] : [],
        partNumbers: partNumberParam ? [partNumberParam] : [],
      }, { emitEvent: false });
    }

    this._websocket.subscribeToTopics(...this._topics);
    this.loadFilterOptions();
    this.loadAll(true);

    for (const topic of this._topics) {
      this._subscriptions.add(
        this._websocket.getTopicObservable(topic).subscribe(() => {
          if (topic === WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED) {
            this.toast.showSuccess(this._translate.instant('checklistOccurrences.newOccurrenceToast'));
          }
          this._reload$.next(false);
        })
      );
    }
  }

  ngOnDestroy(): void {
    this._websocket.unsubscribeFromTopics(...this._topics);
    this._subscriptions.unsubscribe();
  }

  /** Drives the POST/DEPARTMENT grouping toggle and the "Limpar filtros" button. */
  hasActiveFilters(): boolean {
    const v = this.filterForm.value;
    return !!(v.woSapNumbers?.length || v.smtLines?.length || v.partNumbers?.length);
  }

  /** Work Order column is redundant once a specific W.O SAP is filtered — every row shares it. */
  showWorkOrderColumn(section: ChecklistOccurrenceLiveSection): boolean {
    return section.sectionType !== 'OPERATION' && !this.filterForm.value.woSapNumbers?.length;
  }

  private buildFilters(): ChecklistOccurrenceLiveFilters {
    const v = this.filterForm.value;
    const f: ChecklistOccurrenceLiveFilters = {};
    if (v.woSapNumbers?.length) f.woSapNumbers = v.woSapNumbers;
    if (v.smtLines?.length) f.smtLines = v.smtLines;
    if (v.partNumbers?.length) f.partNumbers = v.partNumbers;
    return f;
  }

  loadAll(showLoading: boolean): void {
    if (showLoading) this.isLoading.set(true);
    const filters = this.buildFilters();
    const groupBy = this.groupByControl.value;

    this.service.getSections(filters, groupBy).subscribe({
      next: sections => { this.sections.set(sections); if (showLoading) this.isLoading.set(false); },
      error: () => {
        this.toast.showError(this._translate.instant('errors.loadFailed'));
        if (showLoading) this.isLoading.set(false);
      },
    });
  }

  clearFilters(): void {
    this.filterForm.reset({ woSapNumbers: [], smtLines: [], partNumbers: [] });
  }

  private loadFilterOptions(): void {
    this.service.getFilterOptions().subscribe({
      next: opts => this.filterOptions.set(opts),
      error: () => {},
    });
  }

  sectionTitle(section: ChecklistOccurrenceLiveSection): string {
    if (section.sectionType === 'OPERATION') {
      return `W.O SAP ${section.woSapNumber ?? 'N/A'} | ${section.smtLine ?? 'N/A'}`;
    }
    const key = section.sectionKey;
    if (!key) return 'N/A';
    if (section.sectionType === 'DEPARTMENT') {
      return this._translate.instant('departments.' + key);
    }
    return key;
  }

  setTechniqueSort(direction: 'asc' | 'desc' | null): void {
    this.techniqueSortDirection.set(direction);
  }

  sortedOccurrences(section: ChecklistOccurrenceLiveSection): IChecklistOccurrenceResponse[] {
    const direction = this.techniqueSortDirection();
    if (!direction) return section.occurrences;

    const factor = direction === 'asc' ? 1 : -1;
    return [...section.occurrences].sort((a, b) => (Number(a.technique) - Number(b.technique)) * factor);
  }

  goBack(): void {
    this._location.back();
  }
}
