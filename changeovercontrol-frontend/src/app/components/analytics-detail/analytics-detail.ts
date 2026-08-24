import {Component, input} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';

export interface AnalyticsChangeoverDetailItem {
  woSap: string;
  partNumber: string;
  smtLine: string;
  patterns: string[];
  newOccurrences: number;
  semanticStatus: 'recognized' | 'partial' | 'new';
}

@Component({
  selector: 'app-analytics-detail',
  standalone: true,
  imports: [
    TranslatePipe,
  ],
  templateUrl: './analytics-detail.html',
  styleUrl: './analytics-detail.scss',
})
export class AnalyticsChangeoverDetail {
  public title = input.required<string>();
  public items = input.required<AnalyticsChangeoverDetailItem[]>();
}
