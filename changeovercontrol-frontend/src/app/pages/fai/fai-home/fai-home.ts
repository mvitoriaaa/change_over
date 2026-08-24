import {Component, computed, inject, OnInit, Signal, signal, WritableSignal} from '@angular/core';
import {NavigationEnd, Router, RouterOutlet} from '@angular/router';
import {
  AppBreadcrumbComponent,
  BreadcrumbItem
} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../components/app-tittle/app-title.component';

@Component({
  selector: 'app-fai-home',
  imports: [
    RouterOutlet,
    AppBreadcrumbComponent,
    AppTitleComponent
  ],
  templateUrl: './fai-home.html',
  styleUrl: './fai-home.scss',
})
export class FaiHome implements OnInit {
  private readonly _router: Router = inject(Router);

  protected readonly bIndex: WritableSignal<number> = signal(0);
  protected readonly breadcrumbs: WritableSignal<Array<BreadcrumbItem[]>> = signal([
    [{label: 'Qualidade'}, {label: "FAI"}],
    [{label: 'Qualidade'}, {label: 'FAI'}, {label: "Formulário FAI"}],
    [{label: 'Qualidade'}, {label: 'FAI'}, {label: "Visualizar"}]
  ]);

  protected readonly title: Signal<string> = computed(() => {
    return this.breadcrumbs()[this.bIndex()].at(-1)?.label ?? '';
  });

  constructor() {
    this._router.events.subscribe({
      next: (event) => {
        if (event instanceof NavigationEnd) {
          this.setBreadcrumbIndex(event.url);
        }
      }
    });
  }
  private setBreadcrumbIndex(url: string): void {
    if (url.includes("create")) {
      this.bIndex.set(1);
    } else if (url.includes("view")) {
      this.bIndex.set(2);
    } else {
      this.bIndex.set(0);
    }
  }

  public ngOnInit(): void {
    this.setBreadcrumbIndex(this._router.url);
  }
}
