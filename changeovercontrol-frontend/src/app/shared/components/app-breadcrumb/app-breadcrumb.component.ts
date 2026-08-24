import {CommonModule} from '@angular/common';
import {Component, input} from '@angular/core';
import {TranslatePipe} from '@ngx-translate/core';

export interface BreadcrumbItem {
  label: string;
  translateKey?: string;
}
@Component({
  selector: 'app-breadcrumb',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  templateUrl: './app-breadcrumb.component.html',
  styleUrl: './app-breadcrumb.component.scss',
})
export class AppBreadcrumbComponent {

  breadcrumbs = input.required<BreadcrumbItem[]>();
}
