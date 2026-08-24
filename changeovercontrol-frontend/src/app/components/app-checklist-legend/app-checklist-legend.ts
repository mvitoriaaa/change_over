import {Component} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'app-checklist-legend',
  imports: [
    TranslatePipe,

  ],
  templateUrl: './app-checklist-legend.html',
  styleUrl: './app-checklist-legend.scss',
})
export class AppChecklistLegend{

  constructor(){

  }

}
