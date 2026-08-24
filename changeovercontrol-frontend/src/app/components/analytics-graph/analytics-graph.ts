import {Component, input} from '@angular/core';
import {Tooltip} from 'primeng/tooltip';

export interface AnalyticsGraphItem {
  badge?: string;
  tooltip?: string;

  title: string;
  value: string;
  percentage: number;
}

@Component({
  selector: 'app-analytics-graph',
  standalone: true,
  imports: [Tooltip],
  templateUrl: './analytics-graph.html',
  styleUrl: './analytics-graph.scss',
})

export class AnalyticsGraph {
  public graphTitle = input.required<string>();
  public graphSubtitle = input.required<string>();

  public items = input.required<AnalyticsGraphItem[]>();

  public color = input.required<string>();

  public footer = input<string>();
}
