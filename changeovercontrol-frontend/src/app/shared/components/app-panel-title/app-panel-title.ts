import {Component, input, InputSignal} from '@angular/core';
import {MatExpansionPanelTitle} from '@angular/material/expansion';

@Component({
  selector: 'app-panel-title',
  imports: [
    MatExpansionPanelTitle
  ],
  templateUrl: './app-panel-title.html',
  styleUrl: './app-panel-title.scss',
})
export class AppPanelTitle {
  public readonly title: InputSignal<string> = input.required();
}
