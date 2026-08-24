import {ChangeDetectionStrategy, Component, input} from '@angular/core';

@Component({
  selector: 'app-analytics-card',
  standalone: true,
  imports: [],
  templateUrl: './analytics-card.html',
  styleUrl: './analytics-card.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AnalyticsCard {
  public title = input.required<string>();
  public value = input.required<string | number>();
  public subtitle = input.required<string>();
  public color = input<string>('#1f3b82');
}
