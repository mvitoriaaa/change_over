import {Component, computed, input, signal} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';


export interface AnalyticsSessionItem {
  label: string;
  percentage: number;
  mape?: number;
  value?: number;

  status: 'success' | 'warning' | 'danger';
}

@Component({
  selector: 'app-analytics-session',
  standalone: true,
  imports: [
    TranslatePipe
  ],
  templateUrl: './analytics-session.html',
  styleUrl: './analytics-session.scss',
})
export class AnalyticsSession {
  public title = input.required<string>();
  public subtitle = input.required<string>();
  public footer = input<string>();


  protected activeTab = signal<'recognized' | 'new'>('recognized');

  public recognizedItems = input.required<AnalyticsSessionItem[]>();
  public newItems = input.required<AnalyticsSessionItem[]>();

  protected currentItems = computed(() =>
    this.activeTab() === 'recognized'
      ? this.recognizedItems()
      : this.newItems()
  );
}
