import {Component, input, InputSignal, model, ModelSignal} from '@angular/core';
import {OperatorChecklistItem} from '../operator-checklist-item/operator-checklist-item';
import {MatAccordion} from '@angular/material/expansion';
import {IChecklistResult} from '../../../../models/checklist-execution';

@Component({
  selector: 'app-operator-checklist-items',
  imports: [
    OperatorChecklistItem,
    MatAccordion
  ],
  templateUrl: './operator-checklist-items.html',
  styleUrl: './operator-checklist-items.scss',
})
export class OperatorChecklistItems {
  public readonly itemsOkDict: ModelSignal<Map<number, boolean>> = model.required();
  public readonly results: ModelSignal<Map<number, IChecklistResult>> = model.required();
  public readonly showItems: InputSignal<number[]> = input.required();

  public updateResult(updatedResult: IChecklistResult): void {
    const currentResults = this.results();
    currentResults.set(updatedResult.id, updatedResult);
    this.results.set(currentResults);
  }
}
