import {ChangeDetectionStrategy, Component, computed, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {ActivatedRoute, Router} from '@angular/router';
import {DatePipe} from '@angular/common';
import {FormControl, FormGroup, ReactiveFormsModule} from '@angular/forms';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {MatIconModule} from '@angular/material/icon';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {takeUntilDestroyed, toSignal} from '@angular/core/rxjs-interop';
import {Subject, Subscription} from 'rxjs';
import {debounceTime} from 'rxjs/operators';

import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {AppLanguageButton} from '../../../components/app-language-button/app-language-button';
import {GenericDropdownComponent} from '../../../shared/filter/generic-dropdown/generic-dropdown';
import {TotemPublicService} from '../../../services/checklist/totem-public.service';
import {TotemWebsocketService} from '../../../services/checklist/totem-websocket.service';
import {LangService} from '../../../services/lang-service';
import {NotificationService} from '../../../services/notification-service';
import {WebsocketTopics} from '../../../shared/websocket/enums/websocket-topics';
import {
  ChecklistOccurrenceLiveFilterOptions,
  ChecklistOccurrenceLiveSection,
} from '../../../services/checklist-occurrence-live.service';

@Component({
  selector: 'app-totem-occurrences',
  standalone: true,
  imports: [
    DatePipe,
    ReactiveFormsModule,
    MatProgressBarModule,
    TranslatePipe,
    AppButtonComponent,
    AppLanguageButton,
    GenericDropdownComponent,
    MatIconModule,
  ],
  templateUrl: './totem-occurrences.html',
  styleUrl: './totem-occurrences.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TotemOccurrences implements OnInit, OnDestroy {
  private readonly _route = inject(ActivatedRoute);
  private readonly _router = inject(Router);
  private readonly _totemPublicService = inject(TotemPublicService);
  private readonly _totemWebsocket = inject(TotemWebsocketService);
  private readonly _langService = inject(LangService);
  private readonly _toast = inject(NotificationService);
  private readonly _translate = inject(TranslateService);
  private readonly _langChange = toSignal(this._translate.onLangChange);
  private readonly _subscriptions = new Subscription();

  readonly dtFormat = computed(() => {
    this._langChange();
    return this._translate.instant('checklistDashboard.dtFormat');
  });

  filterOptions = signal<ChecklistOccurrenceLiveFilterOptions>({woSapNumbers: [], smtLines: [], partNumbers: []});
  readonly woSapItems = computed(() => this.filterOptions().woSapNumbers.map(v => ({value: v})));
  readonly smtLineItems = computed(() => this.filterOptions().smtLines.map(v => ({value: v})));
  readonly partNumberItems = computed(() => this.filterOptions().partNumbers.map(v => ({value: v})));

  filterForm = new FormGroup({
    woSapNumbers: new FormControl<string[]>([], {nonNullable: true}),
    smtLines: new FormControl<string[]>([], {nonNullable: true}),
    partNumbers: new FormControl<string[]>([], {nonNullable: true}),
  });

  groupByControl = new FormControl<'POST' | 'DEPARTMENT'>('DEPARTMENT', {nonNullable: true});

  sections = signal<ChecklistOccurrenceLiveSection[]>([]);
  isLoading = signal(false);

  private readonly _reload$ = new Subject<void>();

  private readonly _filterChangeSub = this.filterForm.valueChanges.pipe(
    takeUntilDestroyed(),
  ).subscribe(() => this._reload$.next());

  private readonly _groupByChangeSub = this.groupByControl.valueChanges.pipe(
    takeUntilDestroyed(),
  ).subscribe(() => this._reload$.next());

  private readonly _reloadSub = this._reload$.pipe(
    debounceTime(400),
    takeUntilDestroyed(),
  ).subscribe(() => this.loadAll());

  ngOnInit(): void {
    document.body.classList.add('totem-route');
    this._langService.loadSavedLanguage();

    const params = this._route.snapshot.queryParamMap;
    const woSapParam = params.get('woSap');
    const smtLineParam = params.get('smtLine');
    const partNumberParam = params.get('partNumber');
    if (woSapParam || smtLineParam || partNumberParam) {
      this.filterForm.patchValue({
        woSapNumbers: woSapParam ? [woSapParam] : [],
        smtLines: smtLineParam ? [smtLineParam] : [],
        partNumbers: partNumberParam ? [partNumberParam] : [],
      }, {emitEvent: false});
    }

    this._totemWebsocket.connect();
    this._totemWebsocket.subscribeToTopics(
      WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED,
      WebsocketTopics.CHECKLIST_OPERATION_ENDED,
    );
    this.loadFilterOptions();
    this.loadAll();

    this._subscriptions.add(
      this._totemWebsocket.getTopicObservable(WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED).subscribe(() => {
        this._toast.showSuccess(this._translate.instant('checklistOccurrences.newOccurrenceToast'));
        this._reload$.next();
      })
    );
    this._subscriptions.add(
      this._totemWebsocket.getTopicObservable(WebsocketTopics.CHECKLIST_OPERATION_ENDED).subscribe(() => {
        this._reload$.next();
      })
    );
  }

  ngOnDestroy(): void {
    document.body.classList.remove('totem-route');
    this._totemWebsocket.unsubscribeFromTopics(
      WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED,
      WebsocketTopics.CHECKLIST_OPERATION_ENDED,
    );
    this._subscriptions.unsubscribe();
  }

  hasActiveFilters(): boolean {
    const v = this.filterForm.value;
    return !!(v.woSapNumbers?.length || v.smtLines?.length || v.partNumbers?.length);
  }

  showWorkOrderColumn(section: ChecklistOccurrenceLiveSection): boolean {
    return section.sectionType !== 'OPERATION' && !this.filterForm.value.woSapNumbers?.length;
  }

  sectionTitle(section: ChecklistOccurrenceLiveSection): string {
    if (section.sectionType === 'OPERATION') {
      return `W.O ${section.woSapNumber ?? 'N/A'} | ${section.smtLine ?? 'N/A'}`;
    }
    const key = section.sectionKey;
    if (!key) return 'N/A';
    if (section.sectionType === 'DEPARTMENT') {
      return this._translate.instant('departments.' + key);
    }
    return key;
  }

  loadAll(): void {
    this.isLoading.set(true);
    const v = this.filterForm.value;
    const filters = {
      woSapNumbers: v.woSapNumbers?.length ? v.woSapNumbers : undefined,
      smtLines: v.smtLines?.length ? v.smtLines : undefined,
      partNumbers: v.partNumbers?.length ? v.partNumbers : undefined,
    };
    this._totemPublicService.getLiveSections(filters, this.groupByControl.value).subscribe({
      next: sections => {
        this.sections.set(sections);
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false),
    });
  }

  clearFilters(): void {
    this.filterForm.reset({woSapNumbers: [], smtLines: [], partNumbers: []});
  }

  private loadFilterOptions(): void {
    this._totemPublicService.getLiveFilterOptions().subscribe({
      next: opts => this.filterOptions.set(opts),
      error: () => {},
    });
  }

  goBack(): void {
    this._router.navigate(['/totem']);
  }
}
