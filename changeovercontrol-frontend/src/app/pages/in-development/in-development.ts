import {ChangeDetectionStrategy, Component} from '@angular/core';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {AppInDevelopmentCardComponent} from '../../components/app-in-development-card/app-in-development';

@Component({
  selector: 'in-development',
  standalone: true,
  imports: [MatIconModule, MatButtonModule, AppInDevelopmentCardComponent],
  templateUrl: './in-development.html',
  styleUrl: './in-development.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class InDevelopmentPage {

  constructor() {

  }
}
