import {Component, model, ModelSignal, signal} from '@angular/core';
import {
  AppBreadcrumbComponent,
  BreadcrumbItem
} from "../../../../shared/components/app-breadcrumb/app-breadcrumb.component";
import {AppSearchbarComponent} from "../../../../components/app-searchbar/app-searchbar.component";
import {AppTitleComponent} from "../../../../components/app-tittle/app-title.component";
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'app-operator-checklist-header',
    imports: [
        AppBreadcrumbComponent,
        AppSearchbarComponent,
        AppTitleComponent,
        TranslatePipe
    ],
  templateUrl: './operator-checklist-header.html',
  styleUrl: './operator-checklist-header.scss',
})
export class OperatorChecklistHeader {
  protected readonly breadcrumbs = signal<BreadcrumbItem[]>([
    {label: '', translateKey: 'checklistExecution.breadcrumbs.checklist'},
    {label: '', translateKey: 'checklistExecution.breadcrumbs.operator'}
  ]);
  public readonly searchTerm: ModelSignal<string> = model("");

}
