import {Component, input, InputSignal, model, ModelSignal} from '@angular/core';
import {TotemChecklistItem} from '../totem-checklist-item/totem-checklist-item';
import {MatAccordion} from '@angular/material/expansion';
import {IChecklistResult} from '../../../models/checklist-execution';

@Component({
  selector: 'app-totem-checklist-items',
  imports: [
    TotemChecklistItem,
    MatAccordion
  ],
  templateUrl: './totem-checklist-items.html',
  styleUrl: './totem-checklist-items.scss',
})
export class TotemChecklistItems {
  public readonly itemsOkDict: ModelSignal<Map<number, boolean>> = model.required();
  public readonly results: ModelSignal<Map<number, IChecklistResult>> = model.required();
  public readonly showItems: InputSignal<number[]> = input.required();
  public readonly readonly: InputSignal<boolean> = input(false);

  public updateResult(updatedResult: IChecklistResult): void {
    const currentResults = this.results();
    currentResults.set(updatedResult.id, updatedResult);
    this.results.set(currentResults);
  }
}
