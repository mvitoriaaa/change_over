import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  OnDestroy,
  OnInit,
  Signal,
  signal,
  WritableSignal
} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {KnobModule} from 'primeng/knob';
import {takeUntilDestroyed, toObservable} from '@angular/core/rxjs-interop';
import {of, Subscription} from 'rxjs';
import {catchError, switchMap, tap} from 'rxjs/operators';
import {ChecklistCardData, ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {WebsocketTopics} from '../../../../shared/websocket/enums/websocket-topics';
import {AuthService} from '../../../../services/auth.service';
import {WebsocketService} from '../../../../shared/websocket/services/websocket.service';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {MatProgressBarModule} from '@angular/material/progress-bar';
import {TranslatePipe} from '@ngx-translate/core';
import {NgxEchartsModule} from 'ngx-echarts';
import {ChecklistCard} from '../../../../components/checklist-card/checklist-card';
import {IChecklistExecution} from '../../../../models/checklist-execution';

import {websocketBodyChecklistUpdateResultEvent} from '../../../../shared/websocket/interfaces/websocket-messages';


@Component({
  selector: 'app-current-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, MatIconModule, MatButtonModule, KnobModule, MatProgressSpinnerModule, MatProgressBarModule, NgxEchartsModule, ChecklistCard, TranslatePipe],
  templateUrl: './current-tab.html',
  styleUrl: './current-tab.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CurrentTabComponent implements OnInit, OnDestroy {

  private readonly checklistService = inject(ChecklistExecutionService);
  private readonly websocketService = inject(WebsocketService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  isLoading = signal(true);
  hasError = signal(false);
  private refreshTrigger = signal(0);
  private itemSignals = new Map<number, WritableSignal<ChecklistCardData>>();

  private executionSignals =
    new Map<number, WritableSignal<IChecklistExecution | null>>();


  public getExecutionSignal(
    id: number
  ): Signal<IChecklistExecution | null> | undefined {

    return this.executionSignals
      .get(id)
      ?.asReadonly();

  }


  checklistIds = signal<number[]>([]);

  private loadedAt = new Date();

  private readonly _topics: WebsocketTopics[] = [
    WebsocketTopics.ASSEMBLY_STARTED,
    WebsocketTopics.ASSEMBLY_FINISHED,
    WebsocketTopics.WO_PRIORITY_UPDATED,
    WebsocketTopics.WO_STATUS_UPDATED,
    WebsocketTopics.WO_CREATED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED,
    WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED
  ];
  private subscriptions = new Subscription();

  constructor() {
    toObservable(this.refreshTrigger).pipe(
      tap(() => this.isLoading.set(true)),
      switchMap(() =>
        this.checklistService.getChecklistsInProgress().pipe(
          tap(() => this.isLoading.set(false)),
          catchError(err => {
            this.isLoading.set(false);
            this.hasError.set(true);
            return of([]);
          })
        )
      ),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(items => this.syncItemSignals(items));
  }

  ngOnInit(): void {
    // console.log('[CURRENT TAB INIT]');
    if (this.authService.isAuthenticated()) {


      this.websocketService.connect();
      this.websocketService.subscribeToTopics(...this._topics);

      this._topics.forEach((topic: WebsocketTopics) => {
        this.subscriptions.add(
          this.websocketService
            .getTopicObservable(topic as any)
            .subscribe({
              next: (event) => {
                if (
                  topic ===
                  WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED
                ) {
                  return;
                }

                if (
                  topic ===
                  WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED
                ) {

                  const payload =
                    event as websocketBodyChecklistUpdateResultEvent;

                  const executionSignal =
                    this.executionSignals.get(
                      payload.checklistOperationId
                    );

                  if (executionSignal) {

                    executionSignal.update(current => {

                      if (!current) {
                        return current;
                      }

                      // console.log("payload", payload);

                      return {
                        ...current,
                        departmentSummary:
                        payload.departmentSummary
                      };

                    });

                  }

                  return;
                }
                this.refreshData();
              },
              error: (error) => {
                console.error(
                  '[WS ERROR]',
                  topic,
                  error
                );
              }
            })
        );
      });

      this.refreshData();
    }
  }
  private refreshTimeout?: ReturnType<typeof setTimeout>;

  refreshData(): void {
    clearTimeout(this.refreshTimeout);
    this.refreshTimeout = setTimeout(() => {
      this.refreshTrigger.update(v => v + 1);
    }, 300);
  }

  ngOnDestroy(): void {
    this.websocketService.unsubscribeFromTopics(...this._topics);
    this.subscriptions.unsubscribe();
  }

  public getItemSignal(id: number): Signal<ChecklistCardData> | undefined {
    return this.itemSignals.get(id)?.asReadonly();
  }

  private syncItemSignals(items: ChecklistCardData[]): void {
    this.loadedAt = new Date();
    const incomingIds = items.map(i => i.id);

    items.forEach(item => {
      if (this.itemSignals.has(item.id)) {

        const current =
          this.itemSignals.get(item.id)!();

        if (
          JSON.stringify(current) !==
          JSON.stringify(item)
        ) {
          this.itemSignals.get(item.id)!.set(item);
        }

      }  else {

      this.itemSignals.set(item.id, signal(item));

      const executionSignal =
        signal<IChecklistExecution | null>(null);

      this.executionSignals.set(
        item.id,
        executionSignal
      );

      this.checklistService
        .getChecklistExecutionById(item.id)
        .then(execution => {

          executionSignal.set(execution);

        });

    }
    });

    for (const id of this.itemSignals.keys()) {
      if (!incomingIds.includes(id)) {
        this.itemSignals.delete(id);
        this.executionSignals.delete(id);
      }
    }

    // console.log(
    //   '[CHECKLIST IDS]',
    //   items.map(x => x.id)
    // );


    this.checklistIds.set(incomingIds);
  }

}
