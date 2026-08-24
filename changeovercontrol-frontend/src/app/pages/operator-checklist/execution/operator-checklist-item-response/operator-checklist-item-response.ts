import {
  Component,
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
import {MatRadioButton, MatRadioGroup} from '@angular/material/radio';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';
import {
  IChecklistOccurrenceResponse,
  IChecklistResult,
  IChecklistResultOperator,
  IChecklistResultReport,
  IOccurrenceItem
} from '../../../../models/checklist-execution';
import {ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {ChecklistOccurrenceService} from '../../../../services/checklist/checklist-occurrence-service';
import {AuthService} from '../../../../services/auth.service';
import {NotificationService} from '../../../../services/notification-service';
import {HttpErrorResponse} from '@angular/common/http';
import {TaskStatus} from '../operator-checklist-item/operator-checklist-item';
import {NeedUpdateService} from '../../../../services/need-update-service';
import {AppButtonComponent} from '../../../../components/app-button/app-button.component';
import {StatusChecklist} from '../../../../shared/enums/statusChecklist';
import {OperatorChecklistOcurrence} from '../operator-checklist-ocurrence/operator-checklist-ocurrence';
import {MatDialog} from '@angular/material/dialog';
import {
  OperatorCurrenceHistory
} from '../operator-checklist-ocurrence/operator-currence-history/operator-currence-history';
import {MatTooltipModule} from '@angular/material/tooltip';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

@Component({
  selector: 'app-operator-checklist-item-response',
  imports: [
    MatRadioGroup,
    MatRadioButton,
    ReactiveFormsModule,
    FormsModule,
    AppButtonComponent,
    MatTooltipModule,
    TranslatePipe
  ],
  templateUrl: './operator-checklist-item-response.html',
  styleUrl: './operator-checklist-item-response.scss',
})
export class OperatorChecklistItemResponse implements OnInit {
  private readonly _checklistOpService: ChecklistExecutionService = inject(ChecklistExecutionService);
  private readonly _occurrenceService: ChecklistOccurrenceService = inject(ChecklistOccurrenceService);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly _notification: NotificationService = inject(NotificationService);
  private readonly _updateView: NeedUpdateService = inject(NeedUpdateService);
  private readonly _translate: TranslateService = inject(TranslateService);
  public readonly result: ModelSignal<IChecklistResult> = model.required();
  public readonly status: ModelSignal<TaskStatus> = model.required();
  public readonly disabled: InputSignal<boolean> = input(false);
  public readonly onChangeOption: OutputEmitterRef<string> = output();
  public readonly report: WritableSignal<string> = signal("");
  public readonly occurrences: WritableSignal<IChecklistOccurrenceResponse[]> = signal([]);
  readonly dialog = inject(MatDialog);
  private toastService = inject(NotificationService);
  private _lastCommittedValue: string = '';

  constructor() {
    this._updateView.updateView.subscribe({
      next: (val: string) => {
        if (val !== "") {
          this.configMethod();
        }
      }
    });
  }

  private configMethod(): void {
    if (this.result().resultReports.length > 0) {
      this.result().resultReports.sort((a, b) => new Date(b.time || '').getTime() - new Date(a.time || '').getTime());
      this.report.set(this.result().resultReports[0].report);
    }
    this.loadOccurrences();
  }

  public ngOnInit(): void {
    this._lastCommittedValue = this.result().value ?? '';
    this.configMethod();
    this.loadOccurrences();
  }

  private loadOccurrences(): void {
    const checklistOperationResultId = this.result().id;
    if (!checklistOperationResultId) return;
    this._occurrenceService
      .getAllByChecklistOperationResultId(checklistOperationResultId)
      .then(page => this.occurrences.set(page.content))
      .catch(() => {});
  }

  public onSelectOption(): void {
    // [(ngModel)] already updated result().value before this fires, so we use
    // _lastCommittedValue to get the true previous value for rollback.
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
    this._updateView.subject.next(OperatorChecklistItemResponse.name);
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
      // Spread into a new object so the signal emits a new reference,
      // forcing the radio group to re-render with the reverted value.
      this.result.set({...this.result()});
      this.status.set(prevStatus);
      this.onChangeOption.emit(this.result().value);
      this._updateView.subject.next(OperatorChecklistItemResponse.name);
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
    this._updateView.subject.next(OperatorChecklistItemResponse.name);
    this._checklistOpService.createChecklistResultReport(
      this.result().id,
      {report: this.report(), operatorId: this._authService.getUserId()}
    ).then((res: IChecklistResultReport) => {
      // TODO in next sprint implementation will be processed some data from response
    }).catch((err: HttpErrorResponse) => {
      this.result().resultReports = oldReports;
      this._updateView.subject.next(OperatorChecklistItemResponse.name);
      this._notification.showError(this._translate.instant('checklistExecution.errors.updateResponse'));
    });
  }

  openModalOcurrence() {
    const dialogRef = this.dialog.open(OperatorChecklistOcurrence, {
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
    this.dialog.open(OperatorCurrenceHistory, {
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
