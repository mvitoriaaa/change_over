import {Component, input, InputSignal} from '@angular/core';
import {CustomProgressBar} from '../../../components/custom-progress-bar/custom-progress-bar';
import {IChecklistExecution} from '../../../models/checklist-execution';
import {DatePipe} from '@angular/common';
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'app-totem-checklist-details',
  imports: [
    CustomProgressBar,
    DatePipe,
    TranslatePipe
  ],
  templateUrl: './totem-checklist-details.html',
  styleUrl: './totem-checklist-details.scss',
})
export class TotemChecklistDetails {
  public readonly checklistExecution: InputSignal<IChecklistExecution> = input.required()
  public readonly progressValue: InputSignal<number> = input(0);
  public readonly totalReports: InputSignal<number> = input(0);
  public readonly totalReportsUnsolved: InputSignal<number> = input(0);
  public readonly totalReportsSolved: InputSignal<number> = input(0);
  public readonly itemsToGo: InputSignal<number> = input(0);
  public readonly totalOccurrences: InputSignal<number> = input(0);
}
