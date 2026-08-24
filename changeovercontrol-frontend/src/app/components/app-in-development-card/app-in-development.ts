import {Component, inject} from '@angular/core';

import {TranslatePipe, TranslateService} from '@ngx-translate/core';


@Component({
  selector: 'app-in-development',
  standalone: true,
  imports: [
    TranslatePipe,
  ],
  templateUrl: './app-in-development.html',
  styleUrl: './app-in-development.scss',
})
export class AppInDevelopmentCardComponent {
  private translate = inject(TranslateService);

}

