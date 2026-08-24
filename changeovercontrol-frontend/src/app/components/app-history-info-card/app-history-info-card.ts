import {Component, input} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';

export interface HistoryInfoItem {
  /** Chave de tradução do rótulo (ex.: 'feederListHistory.info.partNumber'). */
  labelKey: string;
  value: string;
}


@Component({
  selector: 'app-history-info-card',
  imports: [TranslatePipe],
  templateUrl: './app-history-info-card.html',
  styleUrl: './app-history-info-card.scss',
})
export class AppHistoryInfoCardComponent {
  items = input.required<HistoryInfoItem[]>();
}
