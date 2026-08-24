import {Component, input} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';
import {IAutoScaleParticipant} from '../../models/checklist-execution';

@Component({
  selector: 'app-escalation-accordion',
  imports: [TranslatePipe],
  templateUrl: './app-escalation-accordion.html',
  styleUrl: './app-escalation-accordion.scss'
})
export class AppEscalationAccordion {
  readonly flowTitle = input.required<string>();
  readonly participants = input.required<IAutoScaleParticipant[]>();

  protected expanded = false;

  protected toggle(): void {
    this.expanded = !this.expanded;
  }
}
