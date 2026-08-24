import {Component, EventEmitter, Output} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';
import {MatTooltipModule} from '@angular/material/tooltip';

@Component({
  selector: 'app-checklist-toggle',
  templateUrl: './app-checklist-toggle.html',
  styleUrl: './app-checklist-toggle.scss',
  imports: [
    TranslatePipe,
    MatTooltipModule
  ]
})
export class AppChecklistToggle {

  @Output()
  viewChange = new EventEmitter<boolean>();

  public selectedView: 'gauge' | 'graph' = 'gauge';

  public toggleView(): void {
    const isGauge = this.selectedView === 'gauge';

    this.selectedView = isGauge ? 'graph' : 'gauge';
    this.viewChange.emit(!isGauge);
  }
}

