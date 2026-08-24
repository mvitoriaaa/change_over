import {ChangeDetectorRef, Component, Inject, inject, OnDestroy} from '@angular/core';
import {DatePipe, NgFor} from '@angular/common';
import {CdkTextareaAutosize} from '@angular/cdk/text-field';
import {AppTitleComponent} from '../../../../../components/app-tittle/app-title.component';
import {MatIconModule} from '@angular/material/icon';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogRef} from '@angular/material/dialog';
import {AppButtonComponent} from '../../../../../components/app-button/app-button.component';
import {MatExpansionModule} from '@angular/material/expansion';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {IChecklistOccurrenceResponse} from '../../../../../models/checklist-execution';
import {WebsocketService} from '../../../../../shared/websocket/services/websocket.service';
import {WebsocketTopics} from '../../../../../shared/websocket/enums/websocket-topics';
import {Subscription} from 'rxjs';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

@Component({
  selector: 'app-operator-currence-history',
  imports: [
    NgFor,
    DatePipe,
    AppTitleComponent,
    MatIconModule,
    AppButtonComponent,
    MatDialogActions,
    MatExpansionModule,
    MatFormFieldModule,
    MatInputModule,
    CdkTextareaAutosize,
    TranslatePipe,
  ],
  templateUrl: './operator-currence-history.html',
  styleUrl: './operator-currence-history.scss',
})
export class OperatorCurrenceHistory implements OnDestroy {

  occurrences: IChecklistOccurrenceResponse[];
  private _subscription: Subscription;
  private readonly _translate: TranslateService = inject(TranslateService);
  private readonly _cdr: ChangeDetectorRef = inject(ChangeDetectorRef);

  get dateFormat(): string {
    return this._translate.instant('checklistExecution.dateTimeFormat');
  }

  constructor(
    private dialogRef: MatDialogRef<OperatorCurrenceHistory>,
    @Inject(MAT_DIALOG_DATA) public data: { occurrences: IChecklistOccurrenceResponse[], checklistOperationResultId: number, liveUpdates?: boolean },
    private _websocket: WebsocketService,
  ) {
    this.occurrences = [...(data?.occurrences ?? [])];
    this._subscription = new Subscription();

    if (data?.liveUpdates !== false) {
      this._subscription.add(
        this._websocket
          .getTopicObservable(WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED)
          .subscribe({
            next: (occurrence) => {
              if (occurrence.checklistOperationResultId !== this.data.checklistOperationResultId) return;
              this.occurrences = [...this.occurrences, occurrence];
            }
          })
      );
    }

    this._subscription.add(
      this._translate.onLangChange.subscribe(() => this._cdr.markForCheck())
    );
  }

  closeModal(): void {
    this.dialogRef.close();
  }

  ngOnDestroy(): void {
    this._subscription.unsubscribe();
  }
}
