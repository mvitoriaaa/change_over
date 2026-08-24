import {ChangeDetectionStrategy, Component, input} from '@angular/core';
import {MatIconModule} from '@angular/material/icon';
import {MatProgressSpinner} from '@angular/material/progress-spinner';

@Component({
  selector: 'app-dashboard-card',
  standalone: true,
  imports: [MatIconModule, MatProgressSpinner],
  templateUrl: './dashboard-card.html',
  styleUrl: './dashboard-card.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DashboardCard {
  title = input.required<string>();
  value = input<string | number>('—');
  subtitle = input<string>('');
  iconName = input<string>('bar_chart');
  accentColor = input<string>('#003E85');
  loading = input<boolean>(false);
}
