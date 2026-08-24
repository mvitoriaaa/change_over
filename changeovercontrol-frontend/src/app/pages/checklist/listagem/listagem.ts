import {ChangeDetectionStrategy, Component, computed, effect, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {AppPageHeaderComponent} from '../../../shared/components/app-page-header/app-page-header.component';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {ChecklistFilters, ChecklistService} from '../../../services/checklist/checklist-service';
import {AppTableComponent, TableColumn} from '../../../components/app-table/app-table.component';
import {Subject, Subscription} from 'rxjs';
import {NotificationService} from '../../../services/notification-service';
import {WebsocketTopics} from '../../../shared/websocket/enums/websocket-topics';
import {WebsocketService} from '../../../shared/websocket/services/websocket.service';
import {AuthService} from '../../../services/auth.service';
import {DatePipe} from '@angular/common';
import {Router} from '@angular/router';
import {toSignal} from '@angular/core/rxjs-interop';

interface PageEvent {
  pageIndex: number;
  pageSize: number;
}

interface SortEvent {
  key: string;
  direction: 'asc' | 'desc';
}

interface ChecklistTableData {
  id: number;
  enable: boolean;

  [key: string]: any;
}

interface TabState {
  data: any[];
  pageIndex: number;
  pageSize: number;
  totalItems: number;
  loading: boolean;
}

@Component({
  selector: 'app-checklist',
  imports: [
    AppPageHeaderComponent,
    AppButtonComponent,
    AppTableComponent,
    TranslatePipe,
  ],
  templateUrl: './listagem.html',
  styleUrl: './listagem.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [DatePipe]
})
export class Listagem implements OnInit, OnDestroy {
  private readonly _topics: WebsocketTopics[] = [WebsocketTopics.CHECKLIST_CREATED];
  private refreshTrigger = signal(0);

  // ✅ _translate PRIMEIRO — os campos abaixo dependem dele
  private readonly _translate: TranslateService = inject(TranslateService);

  private readonly _langChange = toSignal(
    this._translate.onLangChange,
    {initialValue: null}
  );

  protected readonly notFoundtxt = computed(() => {
    this._langChange();
    const tab = this.activeTab();
    return tab === 'ativados'
      ? this._translate.instant('checklist.listagem.notFoundActive')
      : this._translate.instant('checklist.listagem.notFoundDisabled');
  });

  constructor(
    private router: Router,
  ) {
    effect(() => {
      this.refreshTrigger();
    });
  }

  private tabStates = signal<{
    ativados: TabState;
    desativados: TabState;
  }>({
    ativados: {
      data: [],
      pageIndex: 0,
      pageSize: 10,
      totalItems: 0,
      loading: false
    },
    desativados: {
      data: [],
      pageIndex: 0,
      pageSize: 10,
      totalItems: 0,
      loading: false
    }
  });
  pageSizeOptions = signal([5, 10, 25, 50]);

  totalItemsFromServer = computed(() => this.currentTabState().totalItems);
  length = signal(0);
  pageSize = computed(() => this.currentTabState().pageSize);
  pageIndex = computed(() => this.currentTabState().pageIndex);

  private toastService = inject(NotificationService);
  private websocketService = inject(WebsocketService);
  private authService = inject(AuthService);

  private subscriptions = new Subscription();

  currentTabState = computed(() => {
    const states = this.tabStates();
    return this.activeTab() === 'ativados' ? states.ativados : states.desativados;
  });

  filteredData = computed<ChecklistTableData[]>(() => {
    if (this.isLoading()) {
      return [];
    }
    return this.currentTabState().data;
  });

  private destroy$ = new Subject<void>();

  loading: boolean = false;

  ngOnDestroy(): void {
    this.websocketService.unsubscribeFromTopics(...this._topics);
    this.destroy$.next();
    this.destroy$.complete();
  }

  ngOnInit() {
    this.loadChecklistsForTab('ativados', 0, 10);
    if (this.authService.isAuthenticated()) {
      this.websocketService.subscribeToTopics(...this._topics);

      this.subscriptions.add(
        this.websocketService
          .getTopicObservable(WebsocketTopics.CHECKLIST_CREATED)
          .subscribe((newChecklist) => {
            this.toastService.showSuccess(newChecklist.message || "Nova Checklist criada com sucesso.");
          })
      );
    }
  }

  isLoading = computed(() => {
    return this.checklistService.loading();
  });

  private loadChecklistsForTab(tab: 'ativados' | 'desativados', page: number = 0, size: number = 10): void {
    this.updateTabState(tab, {loading: true});

    const filters: ChecklistFilters = {
      templateNames: [],
      status: [],
      enable: tab === 'ativados' ? true : false,
    };

    const serviceCall = tab === 'ativados'
      ? this.checklistService.getFilteredActivateChecklists(filters, page, size, 'asc')
      : this.checklistService.getFilteredInactiveChecklists(filters, page, size, 'asc');

    serviceCall.subscribe({
      next: (response) => {
        const processedData = response.tableData.map((item) => {
          let totalMinutes = 0;

          if (item.totalTime) {
            const [hours, minutes] = item.totalTime.split(':').map(Number);
            totalMinutes = (hours || 0) * 60 + (minutes || 0);
          } else {
            console.warn(
              `O campo "totalTime" está nulo ou indefinido para o item com id ${item.id}`
            );
          }

          return {
            id: item.id ?? 0,
            status: item.status || 'PENDING',
            enable: item.enable || true,
            ...item,
            totalTime: totalMinutes,
          };
        });

        this.updateTabState(tab, {
          data: processedData,
          pageIndex: page,
          pageSize: size,
          totalItems: response.totalElements,
          loading: false
        });
      },
      error: (error) => {
        console.error('Erro ao carregar checklists:', error);
        this.updateTabState(tab, {loading: false});
      }
    });
  }

  private updateTabState(tab: 'ativados' | 'desativados', updates: Partial<TabState>): void {
    this.tabStates.update(states => ({
      ...states,
      [tab]: {
        ...states[tab],
        ...updates
      }
    }));
  }

  tableData: any[] = [];
  tableColumns: TableColumn[] = [
    {key: 'templateName', label: 'checklistList.name', type: 'text'},
    {key: 'totalTime', label: 'checklistList.totalTime'},
    {key: 'dataAbertura', label: 'checklistList.registrationDate', type: 'date'},
    {key: 'actions', label: 'checklistList.actions', type: 'checklist'}
  ];

  private checklistService = inject(ChecklistService);
  private searchInput = signal('');

  activeTab = signal<'ativados' | 'desativados'>('ativados');
  breadcrumbs = signal([
    {label: 'checklist.listagem.breadcrumbTitle'}, {label: 'checklist.listagem.breadcrumbSubtitle'},
  ]);

  selectTab(tab: 'ativados' | 'desativados'): void {
    this.activeTab.set(tab);

    const currentSize = this.tabStates()[tab].pageSize;
    this.loadChecklistsForTab(tab, 0, currentSize);
  }

  onSearchChange(searchValue: string): void {
    const currentTab = this.activeTab();
    this.updateTabState(currentTab, {loading: true});
    this.searchInput.set(searchValue);

    if (searchValue.trim() === '') {
      const currentState = this.currentTabState();
      this.loadChecklistsForTab(currentTab, 0, currentState.pageSize);
      return;
    }

    const currentState = this.currentTabState();
    const filters: ChecklistFilters = {
      templateNames: [searchValue],
      status: [],
    };

    const serviceCall = currentTab === 'ativados'
      ? this.checklistService.getFilteredActivateChecklists(filters, 0, currentState.pageSize, 'desc')
      : this.checklistService.getFilteredInactiveChecklists(filters, 0, currentState.pageSize, 'desc');

    serviceCall.subscribe({
      next: (response) => {
        const processedData = response.tableData.map((item) => {
          const [hours, minutes] = item.totalTime.split(':').map(Number);
          const totalMinutes = hours * 60 + minutes;
          return {
            ...item,
            id: item.id ?? 0,
            status: item.status || 'DISABLE',
            totalTime: totalMinutes,
          }
        });

        const filteredData = processedData.filter((item) =>
          currentTab === 'ativados' ? item.enable === true : item.enable === false
        );

        this.updateTabState(currentTab, {
          data: filteredData,
          pageIndex: 0,
          totalItems: response.totalElements,
          loading: false
        });
      },
      error: (error) => {
        console.error('Erro ao buscar checklist pelo Template Name:', error);
        this.updateTabState(currentTab, {loading: false});
      }
    });
  }

  onSortChange(event: any) {
    const sortEvent: SortEvent = {
      key: event.key,
      direction: event.direction as 'asc' | 'desc'
    };

    this.checklistService.getChecklists(0, 10, {
      property: sortEvent.key,
      direction: sortEvent.direction
    }).subscribe({
      next: (response) => {
        this.tableData = response.tableData;
      }
    });
  }

  private editChecklist(checklist: any) {
    if (!checklist.id) {
      this.toastService.showError(this._translate.instant('checklist.listagem.errorIdNotFound'));
      return;
    }
    this.router.navigate(['/change-over-control/checklist/edit', checklist.id], {
      state: {checklist, mode: 'edit'}
    });
  }

  onPageChange(event: PageEvent): void {
    const currentTab = this.activeTab();
    this.updateTabState(currentTab, {
      pageIndex: event.pageIndex,
      pageSize: event.pageSize
    });
    this.loadChecklistsForTab(currentTab, event.pageIndex, event.pageSize);
  }

  onChecklistActionClick(event: { action: string; row: ChecklistTableData }): void {
    switch (event.action) {
      case 'view':
        this.router.navigate(['/change-over-control/checklist/view', event.row.id]);
        break;
      case 'edit':
        this.editChecklist(event.row);
        break;
      case 'review':
        this.router.navigate(['/change-over-control/checklist/validate', event.row.id]);
        break;
    }
  }

  onStatusToggle(row: ChecklistTableData, checked: boolean) {
    row.enable = checked;

    this.checklistService.updateChecklistStatus(row.id, checked).subscribe({
      next: () => {
        const message = checked
          ? this._translate.instant('checklist.listagem.successEnabled')
          : this._translate.instant('checklist.listagem.successDisabled');
        this.toastService.showSuccess(message);
        this.loadChecklistsForTab('ativados', this.tabStates().ativados.pageIndex, this.tabStates().ativados.pageSize);
        this.loadChecklistsForTab('desativados', this.tabStates().desativados.pageIndex, this.tabStates().desativados.pageSize);
      },
      error: (error) => {
        console.error(`Erro ao atualizar checklist ID ${row.id}:`, error);
        row.enable = !checked; // reverte o toggle

        if (error.status === 403) {
          this.toastService.showError(this._translate.instant('checklist.listagem.errorForbidden'));
        } else {
          this.toastService.showError(this._translate.instant('checklist.listagem.errorUpdateStatus'));
        }
      },
    });
  }

  openDialog(): void {
    this.router.navigate(['/change-over-control/checklist/cadastro'], {
      state: {mode: 'edit'}
    });
  }
}
