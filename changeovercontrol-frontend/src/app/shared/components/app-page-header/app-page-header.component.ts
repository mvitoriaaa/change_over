import {Component, input, output} from '@angular/core';
import {CommonModule} from '@angular/common';
import {AppBreadcrumbComponent, BreadcrumbItem} from '../app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../components/app-tittle/app-title.component';
import {AppSearchbarComponent} from '../../../components/app-searchbar/app-searchbar.component';

@Component({
  selector: 'app-page-header',
  standalone: true,
  imports: [
    CommonModule,
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppSearchbarComponent
  ],
  templateUrl: './app-page-header.component.html',
  styleUrl: './app-page-header.component.scss'
})
export class AppPageHeaderComponent {
  breadcrumbs = input.required<BreadcrumbItem[]>();
  title = input.required<string>();
  searchPlaceholder = input<string>('Pesquisar');
  searchDisabled = input<boolean>(false);
  showSearch = input<boolean>(true);

  searchChange = output<string>();

  onSearchChange(value: string): void {
    this.searchChange.emit(value);
  }
}
