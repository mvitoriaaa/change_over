import {Component, input} from '@angular/core';
import {Tooltip} from 'primeng/tooltip';
import {NgClass} from '@angular/common';

import {TranslatePipe} from '@ngx-translate/core';


export interface AnalyticsTableColumn {
  field: string;
  header: string;
}

export interface AnalyticsTableRow {
  pattern: string;
  tooltip?: string;
  values: Record<string, number>;
}

@Component({
  selector: 'app-analytics-table',
  standalone: true,
  imports: [
    Tooltip,
    NgClass,
    TranslatePipe,

  ],
  templateUrl: './analytics-table.html',
  styleUrl: './analytics-table.scss',
})
export class AnalyticsTable {
  public tableTitle = input.required<string>();
  public tableSubtitle = input.required<string>();

  public columns = input.required<AnalyticsTableColumn[]>();
  public rows = input.required<AnalyticsTableRow[]>();

  public footer = input<string>();

  protected getIntensityClass(value: number): string {
    if (value >= 12) {
      return 'intensity-5';
    }

    if (value >= 8) {
      return 'intensity-4';
    }

    if (value >= 5) {
      return 'intensity-3';
    }

    if (value >= 3) {
      return 'intensity-2';
    }

    return 'intensity-1';
  }
}
