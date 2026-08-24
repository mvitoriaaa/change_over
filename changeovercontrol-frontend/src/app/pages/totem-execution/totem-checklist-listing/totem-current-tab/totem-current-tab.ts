import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  inject,
  input,
  OnDestroy,
  OnInit,
  Signal,
  signal,
  WritableSignal
} from '@angular/core';
import {takeUntilDestroyed, toObservable} from '@angular/core/rxjs-interop';
import {interval, of, Subject, Subscription} from 'rxjs';
import {catchError, debounceTime, filter, pairwise, switchMap} from 'rxjs/operators';
import {ChecklistCardData} from '../../../../services/checklist/checklist-execution-service';
import {TotemPublicService} from '../../../../services/checklist/totem-public.service';
import {TotemWebsocketService} from '../../../../services/checklist/totem-websocket.service';
import {WebsocketTopics} from '../../../../shared/websocket/enums/websocket-topics';
import {TranslatePipe} from '@ngx-translate/core';
import {IChecklistExecution} from '../../../../models/checklist-execution';
import {websocketBodyChecklistUpdateResultEvent} from '../../../../shared/websocket/interfaces/websocket-messages';

import {TotemChecklistCard} from '../totem-checklist-card/totem-checklist-card';
import {FilterPayload, SmtLine} from '../../../../components/app-filter-modal/app-filter-modal.component';


@Component({
  selector: 'app-totem-current-tab',
  standalone: true,
  imports: [TotemChecklistCard, TranslatePipe],
  templateUrl: './totem-current-tab.html',
  styleUrl: './totem-current-tab.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class TotemCurrentTab implements OnInit, OnDestroy {

  private readonly totemPublicService = inject(TotemPublicService);
  private readonly totemWebsocketService = inject(TotemWebsocketService);
  private readonly destroyRef = inject(DestroyRef);

  searchInput = input<string>('');
  activeFilters = input<FilterPayload>({});
  smtLinesAll = input<SmtLine[]>([]);

  isLoading = signal(true);
  hasError = signal(false);
  private readonly _refreshSubject = new Subject<void>();
  private itemSignals = new Map<number, WritableSignal<ChecklistCardData>>();
  private executionSignals = new Map<number, WritableSignal<IChecklistExecution | null>>();
  checklistIds = signal<number[]>([]);

  filteredIds = computed(() => {
    const term = this.searchInput().toLowerCase().trim();
    const filters = this.activeFilters();
    const allSmtLines = this.smtLinesAll();
    const ids = this.checklistIds();

    const hasSearch = !!term;
    const hasPartNumberFilter = (filters?.partNumbers?.length ?? 0) > 0;
    const hasSmtLineFilter = (filters?.smtLines?.length ?? 0) > 0;

    if (!hasSearch && !hasPartNumberFilter && !hasSmtLineFilter) return ids;

    const selectedSmtLineNames = hasSmtLineFilter
      ? allSmtLines.filter(l => filters.smtLines!.includes(l.id)).map(l => l.name)
      : [];

    return ids.filter(id => {
      const sig = this.itemSignals.get(id);
      if (!sig) return false;
      const item = sig();

      if (hasSearch && !(
        item.woSap.toLowerCase().includes(term) ||
        item.partNumber.toLowerCase().includes(term) ||
        item.lineName.toLowerCase().includes(term)
      )) return false;

      if (hasPartNumberFilter && !filters.partNumbers!.includes(item.partNumber)) return false;

      if (hasSmtLineFilter && !selectedSmtLineNames.includes(item.lineName)) return false;

      return true;
    });
  });

  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.ASSEMBLY_STARTED,
    WebsocketTopics.ASSEMBLY_FINISHED,
    WebsocketTopics.WO_PRIORITY_UPDATED,
    WebsocketTopics.WO_STATUS_UPDATED,
    WebsocketTopics.WO_CREATED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED,
    WebsocketTopics.CHECKLIST_OPERATION_ENDED,
    WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED
  ];
  private subscriptions = new Subscription();

  constructor() {
    // Reconnect → full refresh
    toObservable(this.totemWebsocketService.isConnected).pipe(
      pairwise(),
      filter(([prev, curr]) => !prev && curr),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => this.refreshData());

    // Background refresh stream: batches burst WebSocket events into a single HTTP call.
    // The initial load bypasses this pipeline entirely (see ngOnInit).
    this._refreshSubject.pipe(
      debounceTime(400),
      switchMap(() =>
        this.totemPublicService.getInExecution().pipe(
          catchError(_ => {
            this.hasError.set(true);
            return of([]);
          })
        )
      ),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(items => {
      this.syncItemSignals(items);
    });

    // Periodic fallback: resync list every 30s to catch any missed WebSocket events.
    interval(30000).pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => this.refreshData());
  }

  ngOnInit(): void {
    // Initial load fires immediately, bypassing the debounce meant for WebSocket bursts.
    this.totemPublicService.getInExecution().pipe(
      takeUntilDestroyed(this.destroyRef),
      catchError(_ => {
        this.hasError.set(true);
        return of([]);
      })
    ).subscribe(items => {
      this.isLoading.set(false);
      this.syncItemSignals(items);
    });

    this.totemWebsocketService.connect();
    this.totemWebsocketService.subscribeToTopics(...this._topics);

    this._topics.forEach((topic: WebsocketTopics) => {
      this.subscriptions.add(
        this.totemWebsocketService.getTopicObservable(topic as any).subscribe((event) => {
          if (topic === WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED) {
            const payload = event as websocketBodyChecklistUpdateResultEvent;
            const executionSignal = this.executionSignals.get(payload.checklistOperationId);
            if (executionSignal) {
              executionSignal.update(current => {
                if (!current) return current;
                return { ...current, departmentSummary: payload.departmentSummary };
              });
            }
            return;
          }
          this.refreshData();
        })
      );
    });
  }

  refreshData(): void {
    this._refreshSubject.next();
  }

  ngOnDestroy(): void {
    this.totemWebsocketService.unsubscribeFromTopics(...this._topics);
    this.subscriptions.unsubscribe();
  }

  public getItemSignal(id: number): Signal<ChecklistCardData> | undefined {
    return this.itemSignals.get(id)?.asReadonly();
  }

  public getExecutionSignal(id: number): Signal<IChecklistExecution | null> | undefined {
    return this.executionSignals.get(id)?.asReadonly();
  }

  private syncItemSignals(items: ChecklistCardData[]): void {
    const incomingIds = items.map(i => i.id);

    items.forEach(item => {
      if (this.itemSignals.has(item.id)) {
        this.itemSignals.get(item.id)!.set(item);
      } else {
        this.itemSignals.set(item.id, signal(item));

        const executionSignal = signal<IChecklistExecution | null>(null);
        this.executionSignals.set(item.id, executionSignal);

        this.totemPublicService.getChecklistOperationById(item.id)
          .then(execution => executionSignal.set(execution))
          .catch(() => {});
      }
    });

    for (const id of this.itemSignals.keys()) {
      if (!incomingIds.includes(id)) {
        this.itemSignals.delete(id);
        this.executionSignals.delete(id);
      }
    }
    this.checklistIds.set(incomingIds);
  }

}
