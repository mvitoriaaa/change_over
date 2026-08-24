import {Component} from '@angular/core';
import {RouterLink} from '@angular/router';
import {AppSearchbarComponent} from '../../../components/app-searchbar/app-searchbar.component';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';

@Component({
  selector: 'app-fai-list',
  imports: [
    RouterLink,
    AppSearchbarComponent,
    AppButtonComponent
  ],
  templateUrl: './fai-list.html',
  styleUrl: './fai-list.scss',
})
export class FaiList {

  public onSearch(event: string): void {

  }
}
