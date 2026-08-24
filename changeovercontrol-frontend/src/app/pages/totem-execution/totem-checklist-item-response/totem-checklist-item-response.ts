import {
  Component,
  DestroyRef,
  inject,
  input,
  InputSignal,
  model,
  ModelSignal,
  OnInit,
  output,
  OutputEmitterRef,
  signal,
  WritableSignal
} from '@angular/core';
import {takeUntilDestroyed} from '@angular/core/rxjs-interop';
import {MatRadioButton, MatRadioGroup} from '@angular/material/radio';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';
import {
  IChecklistOccurrenceResponse,
  IChecklistResult,
  IChecklistResultOperator,
  IChecklistResultReport,
  IOccurrenceItem
} from '../../../models/checklist-execution';
import {ChecklistExecutionService} from '../../../services/checklist/checklist-execution-service';
import {ChecklistOccurrenceService} from '../../../services/checklist/checklist-occurrence-service';
import {TotemPublicService} from '../../../services/checklist/totem-public.service';
import {AuthService} from '../../../services/auth.service';
import {NotificationService} from '../../../services/notification-service';
import {HttpErrorResponse} from '@angular/common/http';
import {TaskStatus} from '../totem-checklist-item/totem-checklist-item';
import {NeedUpdateService} from '../../../services/need-update-service';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {StatusChecklist} from '../../../shared/enums/statusChecklist';
import {TotemChecklistOcurrence} from '../totem-checklist-ocurrence/totem-checklist-ocurrence';
import {MatDialog} from '@angular/material/dialog';
import {TotemCurrenceHistory} from '../totem-checklist-ocurrence/totem-currence-history/totem-currence-history';
import {MatTooltipModule} from '@angular/material/tooltip';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {TotemWebsocketService} from '../../../services/checklist/totem-websocket.service';
import {WebsocketTopics} from '../../../shared/websocket/enums/websocket-topics';

@Component({
  selector: 'app-totem-checklist-item-response',
  imports: [
    MatRadioGroup,
    MatRadioButton,
    ReactiveFormsModule,
    FormsModule,
    AppButtonComponent,
    MatTooltipModule,
    TranslatePipe
  ],
  templateUrl: './totem-checklist-item-response.html',
  styleUrl: './totem-checklist-item-response.scss',
})
export class TotemChecklistItemResponse implements OnInit {
  private readonly _checklistOpService: ChecklistExecutionService = inject(ChecklistExecutionService);
  private readonly _occurrenceService: ChecklistOccurrenceService = inject(ChecklistOccurrenceService);
  private readonly _totemPublicService: TotemPublicService = inject(TotemPublicService);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly _notification: NotificationService = inject(NotificationService);
  private readonly _updateView: NeedUpdateService = inject(NeedUpdateService);
  private readonly _translate: TranslateService = inject(TranslateService);
  private readonly _totemWebsocket: TotemWebsocketService = inject(TotemWebsocketService);
  private readonly _destroyRef: DestroyRef = inject(DestroyRef);
  public readonly result: ModelSignal<IChecklistResult> = model.required();
  public readonly status: ModelSignal<TaskStatus> = model.required();
  public readonly disabled: InputSignal<boolean> = input(false);
  public readonly onChangeOption: OutputEmitterRef<string> = output();
  public readonly report: WritableSignal<string> = signal("");
  public readonly occurrences: WritableSignal<IChecklistOccurrenceResponse[]> = signal([]);
  readonly dialog = inject(MatDialog);
  private toastService = inject(NotificationService);
  private _lastCommittedValue: string = '';

  constructor() {}

  private configMethod(): void {
    if (this.result().resultReports.length > 0) {
      this.result().resultReports.sort((a, b) => new Date(b.time || '').getTime() - new Date(a.time || '').getTime());
      this.report.set(this.result().resultReports[0].report);
    }
  }

  public ngOnInit(): void {
    this._lastCommittedValue = this.result().value ?? '';
    this.configMethod();
    this.loadOccurrences();
    this._updateView.updateView.subscribe({
      next: (val: string) => {
        if (val !== "") {
          this.configMethod();
        }
      }
    });
    this._totemWebsocket
      .getTopicObservable(WebsocketTopics.CHECKLIST_OCCURRENCE_CREATED)
      .pipe(takeUntilDestroyed(this._destroyRef))
      .subscribe((occurrence: IChecklistOccurrenceResponse) => {
        if (occurrence.checklistOperationResultId !== this.result().id) return;
        this.occurrences.update(list => [...list, occurrence]);
      });
  }

  private loadOccurrences(): void {
    const checklistOperationResultId = this.result().id;
    if (!checklistOperationResultId) return;

    this._totemPublicService.getOccurrencesByResultId(checklistOperationResultId)
      .then(page => this.occurrences.set(page.content))
      .catch(() => {});
  }

  public onSelectOption(): void {
    const prevVal: string = this._lastCommittedValue;
    const prevStatus: TaskStatus = structuredClone(this.status());
    const prevEndTime: string | null = this.result().endTime ?? null;
    const prevOperatorsCount: number = this.result().operators.length;
    if (this.result().value === 'NAO') {
      this.status.set('pending');
    } else {
      this.result().endTime = new Date().toISOString();
      this.status.set('done');
    }
    const loggedUser = this._authService.getLoggedUser();
    const operatorDepartments = loggedUser.departments?.map((dept: any) => dept.id) || [1];

    const operator: IChecklistResultOperator = {
      operatorName: this._authService.getUserName(),
      operatorId: this._authService.getUserId(),
      time: new Date().toISOString(),
      action: "RESPONSE",
      id: 0,
      value: this.result().value
    };
    this.result().operators.push(operator);
    this.onChangeOption.emit(this.result().value);
    this._updateView.subject.next(TotemChecklistItemResponse.name);
    this._checklistOpService.updateChecklistItemResult(
      this.result().id,
      {
        operatorName: operator.operatorName,
        operatorId: operator.operatorId,
        operatorDepartmentIds: operatorDepartments,
        value: this.result().value
      }
    ).then((res: IChecklistResult)=> {
      this.result().value = res.value;
      if (res.endTime) this.result().endTime = res.endTime;
      this.result().operators = res.operators;
      this._lastCommittedValue = res.value ?? '';
    }).catch((err: HttpErrorResponse)=> {
      this.result().value = prevVal;
      this.result().endTime = prevEndTime;
      this.result().operators = this.result().operators.slice(0, prevOperatorsCount);
      this.result.set({...this.result()});
      this.status.set(prevStatus);
      this.onChangeOption.emit(this.result().value);
      this._updateView.subject.next(TotemChecklistItemResponse.name);
      this._notification.showError(this._translate.instant('checklistExecution.errors.updateResponse'));
    });
  }

  public onSaveReport(): void {
    if (this.report().trim() === "") {
      this._notification.showInfo(this._translate.instant('checklistExecution.info.fillOccurrenceField'));
      return;
    }

    const oldReports: IChecklistResultReport[] = structuredClone(this.result().resultReports);
    this.result().resultReports.push({
      id: 100000000,
      report: this.report(),
      time: new Date().toISOString(),
    });
    this._updateView.subject.next(TotemChecklistItemResponse.name);
    this._checklistOpService.createChecklistResultReport(
      this.result().id,
      {report: this.report(), operatorId: this._authService.getUserId()}
    ).then((res: IChecklistResultReport) => {
      // TODO in next sprint implementation will be processed some data from response
    }).catch((err: HttpErrorResponse) => {
      this.result().resultReports = oldReports;
      this._updateView.subject.next(TotemChecklistItemResponse.name);
      this._notification.showError(this._translate.instant('checklistExecution.errors.updateResponse'));
    });
  }

  openModalOcurrence() {
    const dialogRef = this.dialog.open(TotemChecklistOcurrence, {
      autoFocus: false,
      data: {
        index: this.occurrences().length + 1,
      },
    });

    dialogRef.afterClosed().subscribe((formValue: IOccurrenceItem | undefined) => {
      if (!formValue) return;
      const checklistOperationResultId = this.result().id;
      if (!checklistOperationResultId) return;
      this._occurrenceService.create({
        checklistOperationResultId,
        technique: formValue.technique,
        occurrence: formValue.problem,
        solution: formValue.solution,
        feedback: false,
      }).then(saved => {
        this.occurrences.update(list => [...list, saved]);
        this.toastService.showSuccess(this._translate.instant('checklistExecution.success.occurrenceAdded'));
      }).catch(() => {
        this._notification.showError(this._translate.instant('checklistExecution.errors.saveOccurrence'));
      });
    });
  }

  openModalBar() {
    this.dialog.open(TotemCurrenceHistory, {
      panelClass: 'filter-modal-container',
      hasBackdrop: true,
      disableClose: true,
      data: {
        occurrences: this.occurrences(),
        checklistOperationResultId: this.result().id,
      },
    });
  }


  protected readonly ChecklistStatus = StatusChecklist;
}
