import {Component} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'app-logo',
  standalone: true,
  imports: [
    TranslatePipe
  ],
  templateUrl: './app-logo.html',
  styleUrl: './app-logo.scss',
})
export class AppLogo {

}
