import {ChangeDetectionStrategy, Component, Inject, inject, Signal} from '@angular/core';
import {DatePipe} from '@angular/common';
import {toSignal} from '@angular/core/rxjs-interop';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogRef} from '@angular/material/dialog';
import {MatIconModule} from '@angular/material/icon';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {AppTitleComponent} from '../../../../components/app-tittle/app-title.component';
import {AppButtonComponent} from '../../../../components/app-button/app-button.component';
import {
  ChecklistAction,
  IChecklistOccurrenceResponse,
  IChecklistResultOperator
} from '../../../../models/checklist-execution';
import {RESPONSE_LABEL_KEYS_BY_VALUE} from '../checklist-response-labels';

const ACTION_LABEL_KEYS_BY_ACTION: Record<ChecklistAction, string> = {
  PLAY: 'checklistView.actionsHistory.actions.play',
  RESPONSE: 'checklistView.actionsHistory.actions.response',
  REPORT: 'checklistView.actionsHistory.actions.report'
};

const ACTION_ICONS_BY_ACTION: Record<ChecklistAction, string> = {
  PLAY: 'play_arrow',
  RESPONSE: 'task_alt',
  REPORT: 'note_alt'
};

interface IActionsHistoryDialogData {
  actions: IChecklistResultOperator[];
  occurrences: IChecklistOccurrenceResponse[];
  itemPosition: number;
  itemDescription: string;
}

interface ITimelineEntry {
  id: string;
  labelKey: string;
  icon: string;
  registration: string;
  valueLabelKey: string;
  occurrenceText: string;
  solutionText: string;
  time: string;
  isOccurrence: boolean;
  occurrenceIndex: number | null;
}

@Component({
  selector: 'app-operator-actions-history',
  imports: [
    DatePipe,
    AppTitleComponent,
    AppButtonComponent,
    MatIconModule,
    MatDialogActions,
    TranslatePipe
  ],
  templateUrl: './operator-actions-history.html',
  styleUrl: './operator-actions-history.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperatorActionsHistory {
  private readonly _translate: TranslateService = inject(TranslateService);

  public readonly entries: ITimelineEntry[];

  protected readonly dateTimeFormat: Signal<string> = toSignal(
    this._translate.stream('checklistExecution.dateTimeFormat'),
    {initialValue: "dd/MM/yyyy 'às' HH:mm"}
  );

  constructor(
    private dialogRef: MatDialogRef<OperatorActionsHistory>,
    @Inject(MAT_DIALOG_DATA) public data: IActionsHistoryDialogData,
  ) {
    this.entries = this.buildTimeline(data);
  }

  public closeModal(): void {
    this.dialogRef.close();
  }

  /**
   * Une ações do operador e ocorrências em uma única linha do tempo cronológica.
   * Ações REPORT são omitidas porque o backend grava uma para cada ocorrência
   * criada — a própria ocorrência (com texto) representa o evento.
   */
  private buildTimeline(data: IActionsHistoryDialogData): ITimelineEntry[] {
    const actionEntries: ITimelineEntry[] = (data?.actions ?? [])
      .filter((action: IChecklistResultOperator) => action.action !== 'REPORT')
      .map((action: IChecklistResultOperator) => ({
        id: `action-${action.id}`,
        labelKey: ACTION_LABEL_KEYS_BY_ACTION[action.action] ?? '',
        icon: ACTION_ICONS_BY_ACTION[action.action] ?? 'history',
        registration: action.operatorId,
        valueLabelKey: action.value ? (RESPONSE_LABEL_KEYS_BY_VALUE[action.value] ?? '') : '',
        occurrenceText: '',
        solutionText: '',
        time: action.time,
        isOccurrence: false,
        occurrenceIndex: null
      } satisfies ITimelineEntry));

    const occurrenceEntries: ITimelineEntry[] = (data?.occurrences ?? [])
      .map((occurrence: IChecklistOccurrenceResponse) => ({
        id: `occurrence-${occurrence.id}`,
        labelKey: ACTION_LABEL_KEYS_BY_ACTION.REPORT,
        icon: ACTION_ICONS_BY_ACTION.REPORT,
        registration: occurrence.createdBy,
        valueLabelKey: '',
        occurrenceText: occurrence.occurrence,
        solutionText: occurrence.solution ?? '',
        time: occurrence.createdAt,
        isOccurrence: true,
        occurrenceIndex: null
      } satisfies ITimelineEntry));

    const timeline = [...actionEntries, ...occurrenceEntries]
      .sort((entryA, entryB) => new Date(entryA.time).getTime() - new Date(entryB.time).getTime());

    // Numera as ocorrências pela ordem cronológica em que aparecem na linha do tempo.
    let occurrenceCount = 0;
    for (const entry of timeline) {
      if (entry.isOccurrence) {
        occurrenceCount += 1;
        entry.occurrenceIndex = occurrenceCount;
      }
    }

    return timeline;
  }
}
