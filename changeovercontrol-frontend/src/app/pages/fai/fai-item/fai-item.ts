import {Component, input, InputSignal, output, OutputEmitterRef} from '@angular/core';
import {IFaiGroupItem} from '../../../models/fai';
import {MatIconModule} from '@angular/material/icon';
import {MatTooltipModule} from '@angular/material/tooltip';

@Component({
  selector: 'app-fai-item',
  imports: [
    MatIconModule,
    MatTooltipModule
  ],
  templateUrl: './fai-item.html',
  styleUrl: './fai-item.scss',
})
export class FaiItem {
  public readonly item: InputSignal<IFaiGroupItem> = input.required();
  public readonly disabled: InputSignal<boolean> = input(false);
  public readonly onDelete: OutputEmitterRef<void> = output();
  public readonly onEdit: OutputEmitterRef<void> = output();
}
