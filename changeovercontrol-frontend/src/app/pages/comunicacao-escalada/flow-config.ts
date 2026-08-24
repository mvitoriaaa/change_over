import {BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';

export interface FlowConfig {
  mode: 'AUTO_SCALE' | 'approval';
  isChecklist: boolean;
  showDelayMinutes: boolean;
  showSequential: boolean;
  showUseTo: boolean;
  showResponsibilityInTable: boolean;
  /** Label da coluna de responsabilidade na tabela: "Nível" (escalada) ou "Tipo" (approval). */
  responsibilityColumnLabel: string;
  /** Label da coluna de telefone: "Celular corporativo" (escalada) ou "WhatsApp" (approval). */
  phoneColumnLabel: string;
  formTitle: string;
  formSectionLabel: string;
  formRoute: string;
  editRouteBase: string;
  viewRouteBase: string;
  listRoute: string;
  listTitle: string;
  newButtonLabel: string;
  listBreadcrumbs: BreadcrumbItem[];
  formBreadcrumbs: BreadcrumbItem[];
  editBreadcrumbs: BreadcrumbItem[];
  viewBreadcrumbs: BreadcrumbItem[];
}

export const ESCALADA_CONFIG: FlowConfig = {
  mode: 'AUTO_SCALE',
  isChecklist: false,
  showDelayMinutes: true,
  showSequential: false,
  showUseTo: false,
  showResponsibilityInTable: true,
  responsibilityColumnLabel: 'flow.config.escalada.responsibilityLabel',
  phoneColumnLabel: 'flow.config.escalada.phoneLabel',
  formTitle: 'flow.config.escalada.formTitle',
  formSectionLabel: 'flow.config.escalada.formSection',
  formRoute: '/change-over-control/comunicacao-escalada/cadastro',
  editRouteBase: '/change-over-control/comunicacao-escalada/edit',
  viewRouteBase: '/change-over-control/comunicacao-escalada/view',
  listRoute: '/change-over-control/comunicacao-escalada/listagem',
  listTitle: 'flow.breadcrumbs.listing',
  newButtonLabel: 'buttons.newEscalada',
  listBreadcrumbs: [{ label: '', translateKey: 'flow.breadcrumbs.escalada' }, { label: '', translateKey: 'flow.breadcrumbs.listing' }],
  formBreadcrumbs: [{ label: '', translateKey: 'flow.breadcrumbs.escalada' }, { label: '', translateKey: 'flow.breadcrumbs.registration' }],
  editBreadcrumbs: [{ label: '', translateKey: 'flow.breadcrumbs.escalada' }, { label: '', translateKey: 'flow.breadcrumbs.edit' }],
  viewBreadcrumbs: [{ label: '', translateKey: 'flow.breadcrumbs.escalada' }, { label: '', translateKey: 'flow.breadcrumbs.view' }],
};

export const APPROVAL_FLOW_CONFIG: FlowConfig = {
  mode: 'approval',
  isChecklist: true,
  showDelayMinutes: false,
  showSequential: true,
  showUseTo: true,
  showResponsibilityInTable: true,
  responsibilityColumnLabel: 'flow.config.approval.responsibilityLabel',
  phoneColumnLabel: 'flow.config.approval.phoneLabel',
  formTitle: 'flow.config.approval.formTitle',
  formSectionLabel: 'flow.config.approval.formSection',
  formRoute: '/change-over-control/cadastros-gerais/fluxo-aprovacoes/cadastro',
  editRouteBase: '/change-over-control/cadastros-gerais/fluxo-aprovacoes/edit',
  viewRouteBase: '/change-over-control/cadastros-gerais/fluxo-aprovacoes/view',
  listRoute: '/change-over-control/cadastros-gerais/fluxo-aprovacoes/listagem',
  listTitle: 'flow.breadcrumbs.listing',
  newButtonLabel: 'buttons.newFlow',
  listBreadcrumbs: [{ label: '', translateKey: 'flow.breadcrumbs.generalRegistrations' }, { label: '', translateKey: 'flow.breadcrumbs.approvalFlow' }, { label: '', translateKey: 'flow.breadcrumbs.listing' }],
  formBreadcrumbs: [{ label: '', translateKey: 'flow.breadcrumbs.generalRegistrations' }, { label: '', translateKey: 'flow.breadcrumbs.approvalFlow' }, { label: '', translateKey: 'flow.breadcrumbs.registration' }],
  editBreadcrumbs: [{ label: '', translateKey: 'flow.breadcrumbs.generalRegistrations' }, { label: '', translateKey: 'flow.breadcrumbs.approvalFlow' }, { label: '', translateKey: 'flow.breadcrumbs.edit' }],
  viewBreadcrumbs: [{ label: '', translateKey: 'flow.breadcrumbs.generalRegistrations' }, { label: '', translateKey: 'flow.breadcrumbs.approvalFlow' }, { label: '', translateKey: 'flow.breadcrumbs.view' }],
};
