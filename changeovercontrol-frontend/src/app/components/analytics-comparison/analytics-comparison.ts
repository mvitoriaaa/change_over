import {Component, input} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';


export interface AnalyticsComparisonItem {
  label: string;
  recognized: number;
  new: number;
}

@Component({
  selector: 'app-analytics-comparison',
  standalone: true,
  imports: [
    TranslatePipe,

  ],
  templateUrl: './analytics-comparison.html',
  styleUrl: './analytics-comparison.scss',
})
export class AnalyticsComparison {
  public title = input.required<string>();
  public subtitle = input.required<string>();

  public items = input.required<AnalyticsComparisonItem[]>();

  public footer = input<string>();
}
