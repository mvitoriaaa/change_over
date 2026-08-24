import {Component, model, ModelSignal, signal} from '@angular/core';
import {BreadcrumbItem} from "../../../shared/components/app-breadcrumb/app-breadcrumb.component";
import {AppSearchbarComponent} from "../../../components/app-searchbar/app-searchbar.component";
import {AppTitleComponent} from "../../../components/app-tittle/app-title.component";
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'app-totem-checklist-header',
  imports: [
    AppSearchbarComponent,
    AppTitleComponent,
    TranslatePipe
  ],
  templateUrl: './totem-checklist-header.html',
  styleUrl: './totem-checklist-header.scss',
})
export class TotemChecklistHeader {
  protected readonly breadcrumbs = signal<BreadcrumbItem[]>([
    {label: '', translateKey: 'checklistExecution.breadcrumbs.checklist'},
    {label: '', translateKey: 'checklistExecution.breadcrumbs.operator'}
  ]);
  public readonly searchTerm: ModelSignal<string> = model("");

}
