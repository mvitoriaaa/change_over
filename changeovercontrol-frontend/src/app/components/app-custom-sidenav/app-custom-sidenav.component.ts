import {Component, computed, EventEmitter, inject, Input, OnInit, Output, signal, WritableSignal} from '@angular/core';
import {NavigationEnd, Router, RouterModule} from '@angular/router';
import {CommonModule, NgOptimizedImage} from '@angular/common';
import {MatListModule} from '@angular/material/list';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {MatMenuModule, MatMenuTrigger} from '@angular/material/menu';
import packageInfo from '../../../../package.json';
import {AuthService} from '../../services/auth.service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {DeviceService} from '../../services/device/device.service';

interface MenuItem {
  icon?: string;
  label: string;
  translateKey?: string;
  route?: string;
  defaultRoute?: string;
  childrenRoutes?: string[];
  children?: MenuItem[];
  roles?: string[];
}

@Component({
  selector: 'app-custom-sidenav',
  standalone: true,
  imports: [
    CommonModule,
    MatListModule,
    MatIconModule,
    RouterModule,
    MatButtonModule,
    MatMenuModule,
    NgOptimizedImage,
    TranslatePipe,
  ],
  templateUrl: './app-custom-sidenav.component.html',
  styleUrl: './app-custom-sidenav.component.scss'
})
export class AppCustomSidenavComponent implements OnInit {
  readonly supportsHover = window.matchMedia('(hover: hover) and (pointer: fine)').matches;
  private readonly _router: Router = inject(Router);
  private readonly authService: AuthService = inject(AuthService);
  private readonly deviceService: DeviceService = inject(DeviceService);
  private readonly _translate: TranslateService = inject(TranslateService);

  getDisplayLabel(item: MenuItem): string {
    return item.translateKey ? this._translate.instant(item.translateKey) : item.label;
  }

  public readonly currentUrl: WritableSignal<string> = signal(this.getCleanUrl(this._router.url));

  sideNavCollapsed = signal(false);

  appVersion = packageInfo.version;

  @Output() toggleSidenav = new EventEmitter<void>();

  @Input() set collapsed(value: boolean) {
    this.sideNavCollapsed.set(value);
  }

  private openMenus = new Set<string>();
  private hoverCloseTimer?: ReturnType<typeof setTimeout>;
  private activeHoverMenu?: MatMenuTrigger;

  isTabletChecklistOperator = false;

  ngOnInit() {
    const isTablet = this.deviceService.isTablet();
    const isChecklistOperator = this.authService.hasChecklistOperator();

    this.isTabletChecklistOperator = isTablet && isChecklistOperator;
  }
  constructor() {
    this._router.events.subscribe({
      next: (event: any) => {
        if (event instanceof NavigationEnd) {
          this.currentUrl.set(this.getCleanUrl(event.urlAfterRedirects));
        }
      }
    });


  }

  private getCleanUrl(url: string): string {
    const cleanUrl = url
      .split('?')[0]
      .split(';')[0]
      .replace(/\/\d+$/, '');
    return cleanUrl.replace("/change-over-control/", "");
  }

  private hasAccess(item: MenuItem, userRoles: string[]): boolean {
    if (userRoles.includes('ADMIN')) return true;
    if (item.children) return item.children.some(child => this.hasAccess(child, userRoles));
    if (!item.roles || item.roles.length === 0) return true;
    return item.roles.some(role => userRoles.includes(role));
  }

  toggleSubmenu(item: MenuItem): void {
    if (this.openMenus.has(item.label)) {
      this.openMenus.delete(item.label);
    } else {
      this.openMenus.add(item.label);
    }
  }

  handleParentClick(event: MouseEvent, item: MenuItem, menuTrigger: MatMenuTrigger): void {
    // Bloqueia qualquer comportamento padrão de <a> e dupla propagação do Material
    event.preventDefault();
    event.stopImmediatePropagation();

    // Se estiver colapsado, abre o menu flutuante e não faz mais nada
    if (this.sideNavCollapsed()) {
      this.cancelHoverClose();
      this.closeActiveHoverMenu(menuTrigger);
      this.activeHoverMenu = menuTrigger;
      menuTrigger.openMenu();
      return;
    }

    // Abre/fecha o submenu inline
    this.toggleSubmenu(item);

    // Só navega se o pai não estiver já ativo
    if (!this.getParentActiveClass(item)) {
      const userRoles = this.authService.getLoggedUser()?.userRoles ?? [];

      // Pega o primeiro filho que tenha rota e que o usuário tenha permissão
      const firstAccessibleChild = item.children
        ?.filter(child => !!child.route)
        .find(child => this.hasAccess(child, userRoles));

      if (firstAccessibleChild) {
        const targetUrl = `/change-over-control/${firstAccessibleChild.route}`;

        // Normaliza a URL atual (sem query params e sem fragmentos)
        const currentUrl = this._router.url.split('?')[0].split(';')[0];

        // Evita navegação dupla se já estiver exatamente nessa rota
        if (currentUrl !== targetUrl) {
          this._router.navigate([targetUrl]);
        }
      }
    }
  }

  // handleParentClick(item: MenuItem, menuTrigger: MatMenuTrigger): void {
  //   if (this.sideNavCollapsed()) {
  //     this.cancelHoverClose();
  //     this.closeActiveHoverMenu(menuTrigger);
  //     this.activeHoverMenu = menuTrigger;
  //     menuTrigger.openMenu();
  //     return;
  //   }
  //
  //   this.toggleSubmenu(item);
  //
  //   if (!this.getParentActiveClass(item)) {
  //     const userRoles = this.authService.getLoggedUser()?.userRoles ?? [];
  //
  //     // Busca o primeiro filho com rota definida e que o usuário tenha acesso
  //     const firstAccessibleChild = item.children
  //       ?.filter(child => !!child.route)
  //       .find(child => this.hasAccess(child, userRoles));
  //
  //     if (firstAccessibleChild) {
  //       this._router.navigate([`/change-over-control/${firstAccessibleChild.route}`]);
  //     }
  //   }
  // }

  // handleParentClick(item: MenuItem, menuTrigger: MatMenuTrigger): void {
  //   if (this.sideNavCollapsed()) {
  //     this.cancelHoverClose();
  //     this.closeActiveHoverMenu(menuTrigger);
  //     this.activeHoverMenu = menuTrigger;
  //     menuTrigger.openMenu();
  //     return;
  //   }
  //
  //   this.toggleSubmenu(item);
  //
  //   if (item.defaultRoute && !this.getParentActiveClass(item)) {
  //     this._router.navigate([`/change-over-control/${item.defaultRoute}`]);
  //   }
  // }

  openSubmenuOnHover(item: MenuItem, menuTrigger: MatMenuTrigger): void {
    if (!this.supportsHover) return;

    this.cancelHoverClose();
    if (!this.sideNavCollapsed()) return;

    this.closeActiveHoverMenu(menuTrigger);
    this.activeHoverMenu = menuTrigger;
    menuTrigger.openMenu();
  }

  closeSubmenuAfterHover(item: MenuItem, menuTrigger: MatMenuTrigger): void {
    if (!this.supportsHover) return;

    if (!this.sideNavCollapsed()) return;

    this.hoverCloseTimer = setTimeout(() => {
      menuTrigger.closeMenu();
      if (this.activeHoverMenu === menuTrigger) {
        this.activeHoverMenu = undefined;
      }
    }, 150);
  }

  cancelHoverClose(): void {
    if (this.hoverCloseTimer) {
      clearTimeout(this.hoverCloseTimer);
      this.hoverCloseTimer = undefined;
    }
  }

  private closeActiveHoverMenu(except?: MatMenuTrigger): void {
    if (this.activeHoverMenu && this.activeHoverMenu !== except) {
      this.activeHoverMenu.closeMenu();
    }

    if (this.activeHoverMenu !== except) {
      this.activeHoverMenu = undefined;
    }
  }

  isOpen(item: MenuItem): boolean {
    return this.openMenus.has(item.label);
  }

  onToggle(): void {
    this.toggleSidenav.emit();
  }

  isSectionActive(item: MenuItem): boolean {
    if (item.route && this._router.url.startsWith(item.route)) {
      return true;
    }
    if (item.children) {
      return item.children.some(
        child => child.route && this._router.url.startsWith(child.route)
      );
    }
    return false;
  }

  isAnySubmenuActive(item: MenuItem): boolean {
    if (!item.children) return false;
    return item.children.some(
      child => child.route && this._router.url.startsWith(child.route)
    );
  }

  getParentActiveClass(item: MenuItem): boolean {
    if (!item.children) return false;

    const auxCurrentUrl = this._router.url;

    return item.children.some(child => {
      if (!child.route) return false;
      const fullChildRoute = `/change-over-control/${child.route}`;
      return auxCurrentUrl === fullChildRoute ||
        auxCurrentUrl.startsWith(fullChildRoute + '/') ||
        auxCurrentUrl.includes(child.route) ||
        (child.childrenRoutes??[]).includes(this.currentUrl());
    });
  }

  isRouteActive(route: string | undefined, childrenRoutes?: string[]): boolean {
    const current = this.currentUrl();
    return (route ? current.includes(route) : false) ||
      (childrenRoutes?.includes(current) ?? false);
  }

  menuItems = signal<MenuItem[]>([
    {icon: 'dashboard', label: "Dashboard", route: 'dashboard', roles: []},
    // {
    //   icon: 'donut_large',
    //   label: 'Relatórios e Análises',
    //   children: [
    //     {label: 'Eficiência de Setup', route: 'relatorios/eficiencia-setup'},
    //     {label: 'Seq. da Produção', route: 'relatorios/sequenciamento-producao'},
    //     {label: 'Detecção de Gargalos', route: 'relatorios/deteccao-gargalos'},
    //     {label: 'Priorização de Tarefas', route: 'relatorios/priorizacao-tarefas'},
    //   ],
    // },
    // {icon: 'gps_fixed', label: 'Rastreabilidade', route: 'rastreabilidade'},
    {
      icon: 'event_available',
      label: 'Planejamento e Priorização',
      translateKey: 'sidenav.planningPrioritization',
      route: 'planejamento-priorizacao',
      roles: ['OPERATOR_PLANNING_PRIORITIZATION', 'TECHNICIAN_PLANNING_PRIORITIZATION', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION'],
    },
    {
      icon: 'developer_board',
      label: 'Produtos',
      translateKey: 'sidenav.products',
      route: 'produtos',
      roles: ['OPERATOR_PRODUCTS', 'TECHNICIAN_PRODUCTS', 'COORDINATOR_PRODUCTS', 'MANAGER_PRODUCTS'],
    },
    // {
    //   icon: 'assignment',
    //   label: 'Feeder List',
    //   translateKey: 'sidenav.feederList',
    //   route: 'feeder-list',
    //   roles: ['OPERATOR_FEEDER_LIST', 'TECHNICIAN_FEEDER_LIST', 'COORDINATOR_FEEDER_LIST', 'MANAGER_FEEDER_LIST'],
    // },
    // {
    //   icon: 'inventory_2',
    //   label: 'Kitting',
    //   translateKey: 'sidenav.kitting',
    //   route: 'kitting',
    //   defaultRoute: 'kitting/wf',
    //   children: [
    //     {
    //       label: 'WF',
    //       translateKey: 'sidenav.wf',
    //       route: 'kitting/wf',
    //       roles: ['OPERATOR_KITTING_WF', 'TECHNICIAN_KITTING_WF', 'COORDINATOR_KITTING_WF', 'MANAGER_KITTING_WF'],
    //     },
    //     {
    //       label: 'Montagem',
    //       translateKey: 'sidenav.assembly',
    //       route: 'montagem',
    //       roles: ['OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY'],
    //     },
    //   ]
    // },
    // {
    //   icon: 'memory',
    //   label: 'Warehouse',
    //   translateKey: 'sidenav.warehouse',
    //   route: 'warehouse',
    //   roles: ['OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE'],
    // },
    {
      icon: 'checklist',
      label: 'Checklist',
      defaultRoute: 'checklist/listagem',
      translateKey: 'sidenav.checklist',
      children: [
        {
          // Cadastro vira template
          label: 'Template',
          translateKey: 'sidenav.checklistManagement',
          route: 'checklist/listagem',
          childrenRoutes: ['checklist/cadastro', 'checklist/edit', 'checklist/view', 'checklist/validate'],
          roles: [ 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'],
        },
        {
          //Operador vira controle
          label: 'Controle',
          translateKey: 'sidenav.operator',
          route: 'checklist/operador',
          childrenRoutes: ['checklist/execucao'],
          roles: ['OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR'],
        },
        {
          label: 'Ocorrências',
          translateKey: 'sidenav.checklistOccurrences',
          route: 'checklist/ocorrencias',
          roles: ['OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR'],
        },
        {
          label: 'Relatórios',
          translateKey: 'sidenav.checklistDashboard',
          route: 'checklist/relatorios',
          roles: ['COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'],
        },
      ]
    },
    // {
    //   icon: 'task',
    //   label: 'FAI',
    //   children: [
    //     {
    //       label: "Cadastros",
    //       route: 'fai',
    //       roles: ['OPERATOR_FAI_MANAGEMENT', 'TECHNICIAN_FAI_MANAGEMENT', 'COORDINATOR_FAI_MANAGEMENT', 'MANAGER_FAI_MANAGEMENT'],
    //     },
    //     {label: "Operador", route: 'fai-cheklist'},
    //   ]
    // },
    {
      icon: 'campaign',
      label: 'Escalada Automática',
      translateKey: 'sidenav.autoEscalation',
      route: 'comunicacao-escalada/listagem',
      childrenRoutes: ['comunicacao-escalada/cadastro', 'comunicacao-escalada/edit', 'comunicacao-escalada/view'],
      roles: ['COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION'],
    },
    {
      icon: 'people_alt',
      label: 'Gestão de Recursos',
      translateKey: 'sidenav.resourceManagement',
      route: 'cadastros-gerais/recursos',
      roles: ['COORDINATOR_RESOURCE_MANAGEMENT', 'MANAGER_RESOURCE_MANAGEMENT'],
    },
    {
      icon: 'note_alt',
      label: 'Cadastros Gerais',
      defaultRoute: 'cadastros-gerais/fluxo-aprovacoes/listagem',
      translateKey: 'sidenav.generalRegistrations',
      children: [
        {
          label: 'Fluxo de Aprovações',
          translateKey: 'sidenav.approvalFlow',
          route: 'cadastros-gerais/fluxo-aprovacoes/listagem',
          childrenRoutes: [
            'cadastros-gerais/fluxo-aprovacoes/cadastro',
            'cadastros-gerais/fluxo-aprovacoes/edit',
            'cadastros-gerais/fluxo-aprovacoes/view',
          ],
          roles: ['COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'],
        },
      ],
    },
    {
      icon: 'account_circle',
      label: 'Usuários',
      translateKey: 'sidenav.users',
      route: 'users/listagem',
      childrenRoutes: ['users/cadastro', 'users/edit', 'users/view'],
      roles: ['ADMIN'],
    },
    {
      icon: 'monitor_heart',
      label: 'Monitor WAHA',
      translateKey: 'sidenav.waha',
      route: 'waha-monitor',
      roles: ['ADMIN'],
    },
    {
      icon: 'menu_book',
      label: 'Manual',
      translateKey: 'sidenav.manual',
      route: 'manual',
      roles: [],
    },
    {
      icon: 'help_outline',
      label: 'Suporte',
      translateKey: 'sidenav.support',
      route: 'support',
      childrenRoutes: [],
      roles: [],
    },
  ]);

  visibleMenuItems = computed(() => {
    const userRoles = this.authService.getLoggedUser()?.userRoles ?? [];

    const isTablet = this.deviceService.isTablet();
    const isTotem = this.deviceService.isTotem();
    const isChecklistOperator = userRoles.includes('OPERATOR_CHECKLIST_OPERATOR');

    // ✅ CASO ESPECIAL: tablet + operador checklist
    if (isTablet && isChecklistOperator) {
      return [
        // {icon: 'dashboard', label: 'Dashboard', route: 'dashboard', roles: []},
        {
          icon: 'checklist',
          label: 'Checklist',
          children: [
            {
              label: "Execução",
              route: 'checklist/operador',
              childrenRoutes: ['checklist/execucao'],
              translateKey: 'sidenav.operator',

            },
            {
              label: 'Ocorrências',
              translateKey: 'sidenav.checklistOccurrences',
              route: 'checklist/ocorrencias',
            }
          ]
        },
        {
          icon: 'help_outline',
          label: 'Suporte',
          translateKey: 'sidenav.support',
          route: 'support',
          childrenRoutes: [],
          roles: []
        }
      ];
    }

    // ✅ comportamento normal
    return this.menuItems()
      .filter(item => {
        if (item.route === 'manual' && (isTotem|| isTablet)) {
          return false;
        }

        return this.hasAccess(item, userRoles);
      })
      .map(item =>
        item.children
          ? {
            ...item,
            children: item.children.filter(child =>
              this.hasAccess(child, userRoles)
            )
          }
          : item
      );
  });
}
