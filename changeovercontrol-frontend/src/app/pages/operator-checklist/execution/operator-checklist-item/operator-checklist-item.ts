import {
  Component,
  computed,
  effect,
  HostListener,
  inject,
  input,
  InputSignal,
  model,
  ModelSignal,
  OnDestroy,
  OnInit,
  Signal,
  signal,
  WritableSignal,
} from '@angular/core';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {MatExpansionPanel, MatExpansionPanelHeader, MatExpansionPanelTitle} from '@angular/material/expansion';
import {ReactiveFormsModule} from '@angular/forms';
import {MatIcon} from '@angular/material/icon';
import {OperatorChecklistItemResponse} from '../operator-checklist-item-response/operator-checklist-item-response';
import {CustomProgressBar} from '../../../../components/custom-progress-bar/custom-progress-bar';
import {TaskIconPipe} from '../../../../shared/pipes/task-icon-pipe';
import {MatIconFontSetPipe} from '../../../../shared/pipes/mat-icon-font-set-pipe';
import {IChecklistResult, IChecklistResultOperator,} from '../../../../models/checklist-execution';
import {TimeToHourPipe} from '../../../../shared/pipes/time-to-hour-pipe';
import {DatePipe} from '@angular/common';
import {ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {AuthService} from '../../../../services/auth.service';
import {HttpErrorResponse} from '@angular/common/http';
import {NotificationService} from '../../../../services/notification-service';
import {NeedUpdateService} from '../../../../services/need-update-service';
import {DeviceService} from '../../../../services/device/device.service';
import {LayoutService} from '../../../../services/sidenav/sidenav.service';

export type TaskStatus = 'todo' | 'doing' | 'pending' | 'done';

interface IProgress {
  realProgress: number;
  viewProgress: number;
  totalTime: string;
  pretendEndTime?: string;
}

@Component({
  selector: 'app-operator-checklist-item',
  imports: [
    MatExpansionPanel,
    MatExpansionPanelHeader,
    MatExpansionPanelTitle,
    ReactiveFormsModule,
    MatIcon,
    OperatorChecklistItemResponse,
    CustomProgressBar,
    TaskIconPipe,
    MatIconFontSetPipe,
    TimeToHourPipe,
    DatePipe,
    TranslatePipe
  ],
  templateUrl: './operator-checklist-item.html',
  styleUrl: './operator-checklist-item.scss',
})
export class OperatorChecklistItem implements OnInit, OnDestroy {
  public readonly index: InputSignal<number> = input.required();
  public readonly itemsOkDict: ModelSignal<Map<number, boolean>> = model.required();
  public readonly result: ModelSignal<IChecklistResult> = model.required();

  private readonly layoutService = inject(LayoutService);

  @HostListener('window:resize')
  onResize(): void {
    this.isTablet = this.deviceService.isTablet();
    this.isPortrait = this.deviceService.isPortrait();
  }


  private readonly _updateView: NeedUpdateService = inject(NeedUpdateService);
  private readonly _checklistOpService: ChecklistExecutionService = inject(ChecklistExecutionService);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly _notification: NotificationService = inject(NotificationService);
  private readonly _translate: TranslateService = inject(TranslateService);
  private readonly _interval: WritableSignal<any> = signal(undefined);
  protected readonly status: WritableSignal<TaskStatus> = signal('todo');

  protected readonly valueBarColor: Signal<string> = computed(() => {
    const progress = this.progress();
    const elapsedMinutes = this.getSecondsFromTime(progress.totalTime);
    const totalEstimatedMinutes = this.getSecondsFromTime(this.result().checklistItem.activityTime);

    // Verifica se o tempo decorrido ultrapassou o total estimado
    if (elapsedMinutes > totalEstimatedMinutes) {
      return "#C83901"; // Cor para quando o tempo decorrido excede
    }

    // Retorna a cor baseada no status, se não ultrapassou o tempo
    if (this.status() === "pending") return "#F57C00";
    if (this.status() === "done") return "#388E3C";
    return "var(--co-text-highlight)";
  });
  public readonly panelOpenState: Signal<boolean> = computed(() => this.status() !== "done");
  protected readonly lastOperator: WritableSignal<string> = signal("");
  protected progress!: WritableSignal<IProgress>;
  protected allRequimentsOk: WritableSignal<boolean> = signal(false);
  private deviceService = inject(DeviceService);

  isTablet = false;
  isPortrait = false;


  constructor() {
    effect(() => {
      this.layoutService.menuCollapsed();

      this.isTablet = this.deviceService.isTablet();
      this.isPortrait = this.deviceService.isPortrait();
    });

    this._updateView.updateView.subscribe({
      next: (val: string) => {
        if (val !== '') {
          this.onUpdateData();
          this.setAllRequimentsOk();
        }
      }
    });
  }

  private setAllRequimentsOk(): void {
    let count: number = 0;
    if (this.result().checklistItem.requirements!.length === 0) {
      this.allRequimentsOk.set(true);
      return;
    }
    this.result().checklistItem.requirements!.forEach((requirement) => {
      if (this.itemsOkDict().get(requirement.id)) count++;
    });

    if (count === this.result().checklistItem.requirements!.length) this.allRequimentsOk.set(true);
  }

  private updateLastOperator(): void {
    const sortedOperators: IChecklistResultOperator[] = this.result().operators
      .sort((a, b) => new Date(b.time).getTime() - new Date(a.time).getTime());
    this.lastOperator.set(sortedOperators?.[0]?.operatorId || '000000');
  };

  private calculateProgress(result: IChecklistResult): IProgress {
    if (!result || !result.startTime) {
      return {
        realProgress: 0,
        viewProgress: 0,
        totalTime: '00:00:00',
        pretendEndTime: undefined,
      } satisfies IProgress;
    }

    const activityTime: string = result.checklistItem.activityTime;
    const startTime = new Date(result.startTime!);

    const currentTime = result.endTime ? new Date(result.endTime) : new Date();
    const [hours, minutes, seconds] = activityTime.split(':').map(Number);
    const plannedDurationMs = (hours * 3600 + minutes * 60 + seconds) * 1000;
    const pretendEndTime = new Date(startTime.getTime() + plannedDurationMs); // Cálculo do pretendEndTime

    const elapsedMs = currentTime.getTime() - startTime.getTime();

    // const realProgress = result.endTime ? 100 : (elapsedMs / plannedDurationMs) * 100;
    // const viewProgress = Math.min(realProgress, 100);
    const realProgress = ((elapsedMs??0) / plannedDurationMs) * 100;
    const viewProgress = realProgress;

    const totalTimeHours = Math.floor(elapsedMs / (1000 * 60 * 60));
    const totalTimeMinutes = Math.floor((elapsedMs % (1000 * 60 * 60)) / (1000 * 60));
    const totalTimeSeconds = Math.floor((elapsedMs % (1000 * 60)) / 1000);

    const totalTime = [
      totalTimeHours.toString().padStart(2, '0'),
      totalTimeMinutes.toString().padStart(2, '0'),
      totalTimeSeconds.toString().padStart(2, '0'),
    ].join(':');

    return {
      realProgress: Math.floor(realProgress),
      viewProgress: Math.floor(viewProgress),
      totalTime,
      pretendEndTime: pretendEndTime.toISOString(), // Adiciona o pretendEndTime formatado
    } satisfies IProgress;
  }

  private configMethod(): void {
    this.updateStatus();
    this.updateLastOperator();
    this.progress = signal(this.calculateProgress(this.result()));
  }

  public ngOnInit(): void {
    this.configMethod();
    this._interval.set(setInterval(() => {
      if (this.result().startTime) this.progress.set(this.calculateProgress(this.result()));
      if (this.result().endTime) clearInterval(this._interval());
    }, 1000));
    this.setAllRequimentsOk();

    this.isTablet = this.deviceService.isTablet();
    this.isPortrait = this.deviceService.isPortrait();


  }

  public ngOnDestroy(): void {
    if (this._interval()) clearInterval(this._interval());
  }

  public updateStatus(): void {
    if (this.result().startTime && !this.result().endTime) {
      this.status.set('doing');
    }
    if (this.result().startTime && this.result().endTime) {
      this.status.set('done');
      this.itemsOkDict().set(this.result().checklistItem.id, true);
    }
    if (this.result().value === "NAO") this.status.set('pending');
  }

  public onStartClick(): void {
    const prevResult = structuredClone(this.result());
    const lastStatus: TaskStatus = structuredClone(this.status());
    if (!this.result().startTime) this.result().startTime = new Date().toISOString();
    this.result().value = "";
    this.status.set('doing');

    const loggedUser = this._authService.getLoggedUser();
    const operatorDepartments = loggedUser.departments?.map((dept: any) => dept.id) || [1];

    const operator: IChecklistResultOperator = {
      operatorName: this._authService.getUserName(),
      operatorId: this._authService.getUserId(),
      time: new Date().toISOString(),
      action: "PLAY",
      id: 0,
      value: null
    };
    this.result().operators.push(operator);
    this.updateLastOperator();
    this._updateView.subject.next(OperatorChecklistItem.name);
    this._checklistOpService.startChecklistItem(
      this.result().id,
      {
        operatorId: operator.operatorId,
        operatorName: operator.operatorName,
        operatorDepartmentIds: operatorDepartments,
      }
    ).then((res: IChecklistResult) => {
      // TODO implement any future business logic
    }).catch((err: HttpErrorResponse) => {
      const wasEscalated = this.result().autoEscalation;
      this.result.set(prevResult);
      if (wasEscalated) this.result().autoEscalation = true;
      this.status.set(lastStatus)
      this.updateLastOperator();
      this._updateView.subject.next(OperatorChecklistItem.name);
      if (err.status === 403) {
        this._notification.showError(this._translate.instant('checklistExecution.errors.accessDenied'));
      } else {
        this._notification.showError(this._translate.instant('checklistExecution.errors.startTask'));
      }

    })
  }

  public onUpdateData(): void {
    this.updateStatus();
    this.updateLastOperator();
    this.progress.set(this.calculateProgress(this.result()));
  }

  private getSecondsFromTime(time: string): number {
    if (!time) {
      return 0; // Retorna 0 se o tempo não for informado
    }

    const [hours, minutes, seconds] = time.split(':').map(Number); // Divide e converte para números
    return hours * 3600 + minutes * 60 + (seconds || 0); // Converte tudo para segundos
  }
}
