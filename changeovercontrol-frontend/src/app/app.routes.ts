import {Routes} from '@angular/router';
import {PlanejamentoPriorizacaoComponent} from './pages/planejamento-priorizacao/planejamento-priorizacao';
import {LoginComponent} from './pages/login/login';
import {Main} from './pages/main/main';
import {loginAuthGuard, mainAuthGuard, routeAuthGuard} from './services/auth-guards';
import {ProdutosComponent} from './pages/produtos/produtos';
import {Listagem} from './pages/checklist/listagem/listagem';
import {Cadastro} from './pages/checklist/cadastro/cadastro';
import {CadastroView} from './pages/checklist/cadastro-view/cadastro-view';
import {OperatorChecklist} from './pages/operator-checklist/operator-checklist';
import {
  OperatorChecklistExecution
} from './pages/operator-checklist/execution/operator-checklist-execution/operator-checklist-execution';
import {OperatorChecklistView} from './pages/operator-checklist/view/operator-checklist-view/operator-checklist-view';
import {Validation} from './pages/checklist/validation/validation';
import {FlowListagem} from './pages/comunicacao-escalada/listagem/escalada-listagem';
import {FlowCadastro} from './pages/comunicacao-escalada/cadastro/escalada-cadastro';
import {APPROVAL_FLOW_CONFIG, ESCALADA_CONFIG} from './pages/comunicacao-escalada/flow-config';
import {UsersListagem} from './pages/users/listagem/listagem';
import {UsersCadastro} from './pages/users/cadastro/cadastro';
import {SignupComponent} from './pages/signup/signup';
import {ResetPasswordComponent} from './pages/reset-password/reset-password';
import {ForgotPasswordComponent} from './pages/forgot-password/forgot-password';
import {InvalidLinkComponent} from './pages/invalid-link/invalid-link';
import {WahaMonitorComponent} from './pages/waha-monitor/waha-monitor';
import {Resources} from './pages/resources/resources';
import {Dashboard} from './pages/dashboard/dashboard';
import {ChecklistHistory} from './pages/checklist/checklist-history/checklist-history';
import {InDevelopmentPage} from './pages/in-development/in-development';
import {ManualPage} from './pages/manual/manual';
import {NotificationsListagem} from './pages/notifications/notifications-listagem';
import {TotemExecution} from './pages/totem-execution/totem-execution';
import {TotemChecklistListing} from './pages/totem-execution/totem-checklist-listing/totem-checklist-listing';
import {TotemOccurrences} from './pages/totem-execution/totem-occurrences/totem-occurrences';
import {ChecklistDashboardComponent} from './pages/checklist/dashboard/checklist-dashboard';
import {ChecklistOccurrencesComponent} from './pages/checklist/occurrences/checklist-occurrences';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full'
  },
  {
    path: 'login',
    component: LoginComponent,
    canActivate: [loginAuthGuard]
  },
  {
    path: 'signup',
    component: SignupComponent,
  },
  {
    path: 'reset-password',
    component: ResetPasswordComponent,
  },
  {
    path: 'forgot-password',
    component: ForgotPasswordComponent,
  },
  {
    path: 'invalid-link',
    component: InvalidLinkComponent,
  },
  {
    path: 'manual',
    component: ManualPage,
    data: { fullscreen: true },
  },
  {
    path: 'totem',
    children: [
      {
        path: '',
        component: TotemChecklistListing
      },
      {
        path: 'ocorrencias',
        component: TotemOccurrences,

      },
      {
        path: ':id',
        component: TotemExecution,
      }
    ]
  },
  {
    path: 'change-over-control',
    component: Main,
    canActivate: [mainAuthGuard],
    children: [
      {
        path: 'dashboard',
        component: Dashboard,
        canActivate: [routeAuthGuard],
        data: {
          roles: [],
          blockForTablet: true
        }
      },
      {
        path: 'planejamento-priorizacao',
        component: PlanejamentoPriorizacaoComponent,
        canActivate: [routeAuthGuard],
        data: {
          roles: ['OPERATOR_PLANNING_PRIORITIZATION', 'TECHNICIAN_PLANNING_PRIORITIZATION', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION']
        }
      },
      {
        path: 'in-development',
        component: InDevelopmentPage,
      },
      {
        path: 'produtos',
        component: ProdutosComponent,
        canActivate: [routeAuthGuard],
        data: {
          roles: ['OPERATOR_PRODUCTS', 'TECHNICIAN_PRODUCTS', 'COORDINATOR_PRODUCTS', 'MANAGER_PRODUCTS']
        }
      },
      // {
      //   path: 'kitting',
      //   component: WfComponent,
      //   canActivate: [routeAuthGuard],
      //   data: {
      //     roles: ['OPERATOR_KITTING_WF', 'TECHNICIAN_KITTING_WF', 'COORDINATOR_KITTING_WF', 'MANAGER_KITTING_WF']
      //   },
      //   children: [
      //     {
      //       path: '',
      //       redirectTo: 'wf',
      //       pathMatch: 'full'
      //     },
      //     {
      //       path: 'wf',
      //       component: WfComponent,
      //     }
      //   ]
      // },
      // {
      //   path: 'feeder-list',
      //   component: FeederList,
      //   canActivate: [routeAuthGuard],
      //   data: {
      //     roles: ['OPERATOR_FEEDER_LIST', 'TECHNICIAN_FEEDER_LIST', 'COORDINATOR_FEEDER_LIST', 'MANAGER_FEEDER_LIST']
      //   }
      // },
      // {
      //   path: 'feeder-list/history/:partNumber',
      //   component: FeederListHistory,
      //   canActivate: [routeAuthGuard],
      //   data: {
      //     roles: ['OPERATOR_FEEDER_LIST', 'TECHNICIAN_FEEDER_LIST', 'COORDINATOR_FEEDER_LIST', 'MANAGER_FEEDER_LIST']
      //   }
      // },
      // {
      //   path: 'warehouse',
      //   component: Warehouse,
      //   canActivate: [routeAuthGuard],
      //   data: {
      //     roles: ['OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE']
      //   }
      // },
      // {
      //   path: 'montagem',
      //   component: MontagemComponent,
      //   canActivate: [routeAuthGuard],
      //   data: {
      //     roles: ['OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY']
      //   }
      // },
      {
        path: 'checklist',
        children: [
          {
            path: 'listagem',
            component: Listagem,
            canActivate: [routeAuthGuard],
            data: {
              roles: ['OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] }
          },
          {
            path: 'cadastro',
            component: Cadastro,
            canActivate: [routeAuthGuard],
            data: { roles: [ 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] }
          },
          {
            path: 'validate/:id',
            component: Validation,
            canActivate: [routeAuthGuard],
            data: { roles: ['COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] }
          },
          {
            path: 'edit/:id',
            component: CadastroView,
            canActivate: [routeAuthGuard],
            data: { roles: ['OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] }
          },
          {
            path: 'view/:id',
            component: CadastroView,
            canActivate: [routeAuthGuard],
            data: { roles: ['OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] }
          },
          {
            path: 'history/:id',
            component: ChecklistHistory,
            canActivate: [routeAuthGuard],
            data: { roles: ['OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] }
          },
          {
            path: 'operador',
            component: OperatorChecklist,
            canActivate: [routeAuthGuard],
            data: {
              roles: ['OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR'],
              tabletOperator: true
            }
          },
          {
            path: 'execucao/:id',
            component: OperatorChecklistExecution,
            canActivate: [routeAuthGuard],
            data: {
              roles: ['OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR'],
              tabletOperator: true
            }
          },
          {
            path: 'visualizacao/:id',
            component: OperatorChecklistView,
            canActivate: [routeAuthGuard],
            data: {
              roles: ['OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR'],
              tabletOperator: true
            }
          },
          {
            path: 'relatorios',
            component: ChecklistDashboardComponent,
            canActivate: [routeAuthGuard],
            data: {
              roles: [
                'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR',
                'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'
              ]
            }
          },
          {
            path: 'ocorrencias',
            component: ChecklistOccurrencesComponent,
            canActivate: [routeAuthGuard],
            data: {
              roles: [
                'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR',
                'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR'
              ],
              tabletOperator: true
            }
          }
        ]
      },
      {
        path: 'comunicacao-escalada',
        children: [
          {
            path: '',
            redirectTo: 'listagem',
            pathMatch: 'full',
          },
          {
            path: 'listagem',
            component: FlowListagem,
            canActivate: [routeAuthGuard],
            data: { flowConfig: ESCALADA_CONFIG, roles: ['COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION'] },
          },
          {
            path: 'cadastro',
            component: FlowCadastro,
            canActivate: [routeAuthGuard],
            data: { flowConfig: ESCALADA_CONFIG, roles: ['COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION'] },
          },
          {
            path: 'edit/:id',
            component: FlowCadastro,
            canActivate: [routeAuthGuard],
            data: { flowConfig: ESCALADA_CONFIG, roles: ['COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION'] },
          },
          {
            path: 'view/:id',
            component: FlowCadastro,
            canActivate: [routeAuthGuard],
            data: { flowConfig: ESCALADA_CONFIG, roles: ['COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION'] },
          },
        ],
      },
      {
        path: 'cadastros-gerais',
        children: [
          {
            path: 'recursos',
            component: Resources,
            canActivate: [routeAuthGuard],
            data: {roles: ['COORDINATOR_RESOURCE_MANAGEMENT', 'MANAGER_RESOURCE_MANAGEMENT']},
          },
          {
            path: 'fluxo-aprovacoes',
            children: [
              {
                path: '',
                redirectTo: 'listagem',
                pathMatch: 'full',
              },
              {
                path: 'listagem',
                component: FlowListagem,
                canActivate: [routeAuthGuard],
                data: { flowConfig: APPROVAL_FLOW_CONFIG, roles: ['COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] },
              },
              {
                path: 'cadastro',
                component: FlowCadastro,
                canActivate: [routeAuthGuard],
                data: { flowConfig: APPROVAL_FLOW_CONFIG, roles: ['COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] },
              },
              {
                path: 'edit/:id',
                component: FlowCadastro,
                canActivate: [routeAuthGuard],
                data: { flowConfig: APPROVAL_FLOW_CONFIG, roles: ['COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] },
              },
              {
                path: 'view/:id',
                component: FlowCadastro,
                canActivate: [routeAuthGuard],
                data: { flowConfig: APPROVAL_FLOW_CONFIG, roles: ['COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT'] },
              },
            ],
          },
        ],
      },
      {
        path: 'users',
        children: [
          {
            path: '',
            redirectTo: 'listagem',
            pathMatch: 'full',
          },
          {
            path: 'listagem',
            component: UsersListagem,
            canActivate: [routeAuthGuard],
            data: { roles: ['ADMIN'] }
          },
          {
            path: 'cadastro',
            component: UsersCadastro,
            canActivate: [routeAuthGuard],
            data: { roles: ['ADMIN'] }
          },
          {
            path: 'edit/:id',
            component: UsersCadastro,
            canActivate: [routeAuthGuard],
            data: { roles: ['ADMIN'] }
          },
          {
            path: 'view/:id',
            component: UsersCadastro,
            canActivate: [routeAuthGuard],
            data: { roles: ['ADMIN'] }
          },
        ],
      },
      {
        path: 'notifications',
        component: NotificationsListagem,
        canActivate: [routeAuthGuard],
        data: {
          roles: [],
          tabletOperator: true
        },
      },
      {
        path: 'waha-monitor',
        component: WahaMonitorComponent,
        canActivate: [routeAuthGuard],
        data: {roles: ['ADMIN']},
      },
      {
        path: 'manual',
        component: ManualPage,
        canActivate: [routeAuthGuard],
        data: { roles: [] }
      },
      {
        path: 'support',
        children: [
          {
            path: '',
            loadComponent: () => import('./pages/support/support').then((m) => m.Support),
            canActivate: [routeAuthGuard],
            data: {
              roles: [],
              tabletOperator: true
            }
          }
        ],
      },
      {
        path: 'fai',
        canActivate: [routeAuthGuard],
        data: {
          roles: ['OPERATOR_FAI_MANAGEMENT', 'TECHNICIAN_FAI_MANAGEMENT', 'COORDINATOR_FAI_MANAGEMENT', 'MANAGER_FAI_MANAGEMENT']
        },
        loadComponent: () => import('./pages/fai/fai-home/fai-home').then((m) => m.FaiHome),
        children: [
          {
            path: '',
            loadComponent: () => import('./pages/fai/fai-list/fai-list').then((m) => m.FaiList)
          },
          {
            path: 'create',
            loadComponent: () => import('./pages/fai/fai-form/fai-form').then((m) => m.FaiForm)
          },
          {
            path: 'view/:id',
            loadComponent: () => import('./pages/fai/fai-view/fai-view').then((m) => m.FaiView)
          }
        ]
      },
    ]
  },
];
