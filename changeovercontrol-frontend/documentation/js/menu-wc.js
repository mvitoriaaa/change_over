'use strict';

customElements.define('compodoc-menu', class extends HTMLElement {
    constructor() {
        super();
        this.isNormalMode = this.getAttribute('mode') === 'normal';
    }

    connectedCallback() {
        this.render(this.isNormalMode);
    }

    render(isNormalMode) {
        let tp = lithtml.html(`
        <nav>
            <ul class="list">
                <li class="title">
                    <a href="index.html" data-type="index-link">change-over-control documentation</a>
                </li>

                <li class="divider"></li>
                ${ isNormalMode ? `<div id="book-search-input" role="search"><input type="text" placeholder="Type to search"></div>` : '' }
                <li class="chapter">
                    <a data-type="chapter-link" href="index.html"><span class="icon ion-ios-home"></span>Getting started</a>
                    <ul class="links">
                                <li class="link">
                                    <a href="overview.html" data-type="chapter-link">
                                        <span class="icon ion-ios-keypad"></span>Overview
                                    </a>
                                </li>

                            <li class="link">
                                <a href="index.html" data-type="chapter-link">
                                    <span class="icon ion-ios-paper"></span>
                                        README
                                </a>
                            </li>
                                <li class="link">
                                    <a href="dependencies.html" data-type="chapter-link">
                                        <span class="icon ion-ios-list"></span>Dependencies
                                    </a>
                                </li>
                                <li class="link">
                                    <a href="properties.html" data-type="chapter-link">
                                        <span class="icon ion-ios-apps"></span>Properties
                                    </a>
                                </li>

                    </ul>
                </li>
                    <li class="chapter modules">
                        <a data-type="chapter-link" href="modules.html">
                            <div class="menu-toggler linked" data-bs-toggle="collapse" ${ isNormalMode ?
                                'data-bs-target="#modules-links"' : 'data-bs-target="#xs-modules-links"' }>
                                <span class="icon ion-ios-archive"></span>
                                <span class="link-name">Modules</span>
                                <span class="icon ion-ios-arrow-down"></span>
                            </div>
                        </a>
                        <ul class="links collapse " ${ isNormalMode ? 'id="modules-links"' : 'id="xs-modules-links"' }>
                            <li class="link">
                                <a href="modules/TemplatePlaygroundModule.html" data-type="entity-link" >TemplatePlaygroundModule</a>
                                    <li class="chapter inner">
                                        <div class="simple menu-toggler" data-bs-toggle="collapse" ${ isNormalMode ?
                                            'data-bs-target="#components-links-module-TemplatePlaygroundModule-a48e698b66bad8be9ff3b78b5db8e15ee6bb54bd2575fdb1bb61a34e76437cc54b2e161854c3d6c97b4c751d05ff3a43b70b87ceffd46d3c5bf53f6f161e3044"' : 'data-bs-target="#xs-components-links-module-TemplatePlaygroundModule-a48e698b66bad8be9ff3b78b5db8e15ee6bb54bd2575fdb1bb61a34e76437cc54b2e161854c3d6c97b4c751d05ff3a43b70b87ceffd46d3c5bf53f6f161e3044"' }>
                                            <span class="icon ion-md-cog"></span>
                                            <span>Components</span>
                                            <span class="icon ion-ios-arrow-down"></span>
                                        </div>
                                        <ul class="links collapse" ${ isNormalMode ? 'id="components-links-module-TemplatePlaygroundModule-a48e698b66bad8be9ff3b78b5db8e15ee6bb54bd2575fdb1bb61a34e76437cc54b2e161854c3d6c97b4c751d05ff3a43b70b87ceffd46d3c5bf53f6f161e3044"' :
                                            'id="xs-components-links-module-TemplatePlaygroundModule-a48e698b66bad8be9ff3b78b5db8e15ee6bb54bd2575fdb1bb61a34e76437cc54b2e161854c3d6c97b4c751d05ff3a43b70b87ceffd46d3c5bf53f6f161e3044"' }>
                                            <li class="link">
                                                <a href="components/TemplatePlaygroundComponent.html" data-type="entity-link" data-context="sub-entity" data-context-id="modules" >TemplatePlaygroundComponent</a>
                                            </li>
                                        </ul>
                                    </li>
                                <li class="chapter inner">
                                    <div class="simple menu-toggler" data-bs-toggle="collapse" ${ isNormalMode ?
                                        'data-bs-target="#injectables-links-module-TemplatePlaygroundModule-a48e698b66bad8be9ff3b78b5db8e15ee6bb54bd2575fdb1bb61a34e76437cc54b2e161854c3d6c97b4c751d05ff3a43b70b87ceffd46d3c5bf53f6f161e3044"' : 'data-bs-target="#xs-injectables-links-module-TemplatePlaygroundModule-a48e698b66bad8be9ff3b78b5db8e15ee6bb54bd2575fdb1bb61a34e76437cc54b2e161854c3d6c97b4c751d05ff3a43b70b87ceffd46d3c5bf53f6f161e3044"' }>
                                        <span class="icon ion-md-arrow-round-down"></span>
                                        <span>Injectables</span>
                                        <span class="icon ion-ios-arrow-down"></span>
                                    </div>
                                    <ul class="links collapse" ${ isNormalMode ? 'id="injectables-links-module-TemplatePlaygroundModule-a48e698b66bad8be9ff3b78b5db8e15ee6bb54bd2575fdb1bb61a34e76437cc54b2e161854c3d6c97b4c751d05ff3a43b70b87ceffd46d3c5bf53f6f161e3044"' :
                                        'id="xs-injectables-links-module-TemplatePlaygroundModule-a48e698b66bad8be9ff3b78b5db8e15ee6bb54bd2575fdb1bb61a34e76437cc54b2e161854c3d6c97b4c751d05ff3a43b70b87ceffd46d3c5bf53f6f161e3044"' }>
                                        <li class="link">
                                            <a href="injectables/HbsRenderService.html" data-type="entity-link" data-context="sub-entity" data-context-id="modules" >HbsRenderService</a>
                                        </li>
                                        <li class="link">
                                            <a href="injectables/TemplateEditorService.html" data-type="entity-link" data-context="sub-entity" data-context-id="modules" >TemplateEditorService</a>
                                        </li>
                                        <li class="link">
                                            <a href="injectables/ZipExportService.html" data-type="entity-link" data-context="sub-entity" data-context-id="modules" >ZipExportService</a>
                                        </li>
                                    </ul>
                                </li>
                            </li>
                </ul>
                </li>
                    <li class="chapter">
                        <div class="simple menu-toggler" data-bs-toggle="collapse" ${ isNormalMode ? 'data-bs-target="#components-links"' :
                            'data-bs-target="#xs-components-links"' }>
                            <span class="icon ion-md-cog"></span>
                            <span>Components</span>
                            <span class="icon ion-ios-arrow-down"></span>
                        </div>
                        <ul class="links collapse " ${ isNormalMode ? 'id="components-links"' : 'id="xs-components-links"' }>
                            <li class="link">
                                <a href="components/AnalyticsComponent.html" data-type="entity-link" >AnalyticsComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/App.html" data-type="entity-link" >App</a>
                            </li>
                            <li class="link">
                                <a href="components/AppBreadcrumbComponent.html" data-type="entity-link" >AppBreadcrumbComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppButtonComponent.html" data-type="entity-link" >AppButtonComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppCustomSidenavComponent.html" data-type="entity-link" >AppCustomSidenavComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppFilterComponent.html" data-type="entity-link" >AppFilterComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppFilterModalComponent.html" data-type="entity-link" >AppFilterModalComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppModalPriorityComponent.html" data-type="entity-link" >AppModalPriorityComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppModalReorderConfirmComponent.html" data-type="entity-link" >AppModalReorderConfirmComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppModalReplaceConfirmComponent.html" data-type="entity-link" >AppModalReplaceConfirmComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppSearchbarComponent.html" data-type="entity-link" >AppSearchbarComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppStatusToastComponent.html" data-type="entity-link" >AppStatusToastComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppSubtitleFilter.html" data-type="entity-link" >AppSubtitleFilter</a>
                            </li>
                            <li class="link">
                                <a href="components/AppTableComponent.html" data-type="entity-link" >AppTableComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppTitleComponent.html" data-type="entity-link" >AppTitleComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppToastComponent.html" data-type="entity-link" >AppToastComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppToastSucessoPrioridadeComponent.html" data-type="entity-link" >AppToastSucessoPrioridadeComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/AppViewDetails.html" data-type="entity-link" >AppViewDetails</a>
                            </li>
                            <li class="link">
                                <a href="components/ChangeOverStatusComponent.html" data-type="entity-link" >ChangeOverStatusComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/CommentsComponent.html" data-type="entity-link" >CommentsComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/ComunicacaoEscaladaComponent.html" data-type="entity-link" >ComunicacaoEscaladaComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/ContainerComponent.html" data-type="entity-link" >ContainerComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/ContentComponent.html" data-type="entity-link" >ContentComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/DashboardComponent.html" data-type="entity-link" >DashboardComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/DepartamentoComponent.html" data-type="entity-link" >DepartamentoComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/DeteccaoGargalosComponent.html" data-type="entity-link" >DeteccaoGargalosComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/Dialog.html" data-type="entity-link" >Dialog</a>
                            </li>
                            <li class="link">
                                <a href="components/EficienciaSetupComponent.html" data-type="entity-link" >EficienciaSetupComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/FilterPartNumberComponent.html" data-type="entity-link" >FilterPartNumberComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/FilterPeriod.html" data-type="entity-link" >FilterPeriod</a>
                            </li>
                            <li class="link">
                                <a href="components/FilterPriority.html" data-type="entity-link" >FilterPriority</a>
                            </li>
                            <li class="link">
                                <a href="components/FormLogin.html" data-type="entity-link" >FormLogin</a>
                            </li>
                            <li class="link">
                                <a href="components/GestaoRecursosComponent.html" data-type="entity-link" >GestaoRecursosComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/KittingComponent.html" data-type="entity-link" >KittingComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/LiberacaoLinhaComponent.html" data-type="entity-link" >LiberacaoLinhaComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/LoginComponent.html" data-type="entity-link" >LoginComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/Main.html" data-type="entity-link" >Main</a>
                            </li>
                            <li class="link">
                                <a href="components/MonitoramentoKpisComponent.html" data-type="entity-link" >MonitoramentoKpisComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/PerfisComponent.html" data-type="entity-link" >PerfisComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/PlanejamentoPriorizacaoComponent.html" data-type="entity-link" >PlanejamentoPriorizacaoComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/PriorizacaoTarefasComponent.html" data-type="entity-link" >PriorizacaoTarefasComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/ProdutosComponent.html" data-type="entity-link" >ProdutosComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/ProfileCard.html" data-type="entity-link" >ProfileCard</a>
                            </li>
                            <li class="link">
                                <a href="components/RastreabilidadeComponent.html" data-type="entity-link" >RastreabilidadeComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/SequenciamentoProducaoComponent.html" data-type="entity-link" >SequenciamentoProducaoComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/TrocaProdutoComponent.html" data-type="entity-link" >TrocaProdutoComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/UsuariosComponent.html" data-type="entity-link" >UsuariosComponent</a>
                            </li>
                            <li class="link">
                                <a href="components/ValidacaoInicialComponent.html" data-type="entity-link" >ValidacaoInicialComponent</a>
                            </li>
                        </ul>
                    </li>
                        <li class="chapter">
                            <div class="simple menu-toggler" data-bs-toggle="collapse" ${ isNormalMode ? 'data-bs-target="#injectables-links"' :
                                'data-bs-target="#xs-injectables-links"' }>
                                <span class="icon ion-md-arrow-round-down"></span>
                                <span>Injectables</span>
                                <span class="icon ion-ios-arrow-down"></span>
                            </div>
                            <ul class="links collapse " ${ isNormalMode ? 'id="injectables-links"' : 'id="xs-injectables-links"' }>
                                <li class="link">
                                    <a href="injectables/AuthService.html" data-type="entity-link" >AuthService</a>
                                </li>
                                <li class="link">
                                    <a href="injectables/BomService.html" data-type="entity-link" >BomService</a>
                                </li>
                                <li class="link">
                                    <a href="injectables/CustomPaginatorIntlService.html" data-type="entity-link" >CustomPaginatorIntlService</a>
                                </li>
                                <li class="link">
                                    <a href="injectables/HbsRenderService.html" data-type="entity-link" >HbsRenderService</a>
                                </li>
                                <li class="link">
                                    <a href="injectables/NotificationService.html" data-type="entity-link" >NotificationService</a>
                                </li>
                                <li class="link">
                                    <a href="injectables/TemplateEditorService.html" data-type="entity-link" >TemplateEditorService</a>
                                </li>
                                <li class="link">
                                    <a href="injectables/WebsocketService.html" data-type="entity-link" >WebsocketService</a>
                                </li>
                                <li class="link">
                                    <a href="injectables/WorkOrderService.html" data-type="entity-link" >WorkOrderService</a>
                                </li>
                                <li class="link">
                                    <a href="injectables/ZipExportService.html" data-type="entity-link" >ZipExportService</a>
                                </li>
                            </ul>
                        </li>
                    <li class="chapter">
                        <div class="simple menu-toggler" data-bs-toggle="collapse" ${ isNormalMode ? 'data-bs-target="#interfaces-links"' :
                            'data-bs-target="#xs-interfaces-links"' }>
                            <span class="icon ion-md-information-circle-outline"></span>
                            <span>Interfaces</span>
                            <span class="icon ion-ios-arrow-down"></span>
                        </div>
                        <ul class="links collapse " ${ isNormalMode ? ' id="interfaces-links"' : 'id="xs-interfaces-links"' }>
                            <li class="link">
                                <a href="interfaces/ApiWorkOrder.html" data-type="entity-link" >ApiWorkOrder</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/AuthCredentials.html" data-type="entity-link" >AuthCredentials</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/AuthResponse.html" data-type="entity-link" >AuthResponse</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/AuthResponse-1.html" data-type="entity-link" >AuthResponse</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/AuthUser.html" data-type="entity-link" >AuthUser</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/BomFilters.html" data-type="entity-link" >BomFilters</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/BomHistoryItem.html" data-type="entity-link" >BomHistoryItem</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/BomItem.html" data-type="entity-link" >BomItem</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/BomItem-1.html" data-type="entity-link" >BomItem</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/BomSortCriteria.html" data-type="entity-link" >BomSortCriteria</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/BomTableResponse.html" data-type="entity-link" >BomTableResponse</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/BreadcrumbItem.html" data-type="entity-link" >BreadcrumbItem</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/CompoDocConfig.html" data-type="entity-link" >CompoDocConfig</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/Detail.html" data-type="entity-link" >Detail</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/DialogData.html" data-type="entity-link" >DialogData</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/DialogData-1.html" data-type="entity-link" >DialogData</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/FilterOption.html" data-type="entity-link" >FilterOption</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/FilterPayload.html" data-type="entity-link" >FilterPayload</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/HistoryItem.html" data-type="entity-link" >HistoryItem</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/HistoryItemDisplay.html" data-type="entity-link" >HistoryItemDisplay</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/MenuItem.html" data-type="entity-link" >MenuItem</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/PaginatedHistoryResponse.html" data-type="entity-link" >PaginatedHistoryResponse</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/PaginatedResponse.html" data-type="entity-link" >PaginatedResponse</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/PaginatedWorkOrdersResponse.html" data-type="entity-link" >PaginatedWorkOrdersResponse</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/PeriodData.html" data-type="entity-link" >PeriodData</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/Priority.html" data-type="entity-link" >Priority</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/Session.html" data-type="entity-link" >Session</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/SmtLine.html" data-type="entity-link" >SmtLine</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/SnackbarData.html" data-type="entity-link" >SnackbarData</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/SortCriteria.html" data-type="entity-link" >SortCriteria</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/TableColumn.html" data-type="entity-link" >TableColumn</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/TableData.html" data-type="entity-link" >TableData</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/Template.html" data-type="entity-link" >Template</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/ToastSuccessData.html" data-type="entity-link" >ToastSuccessData</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/WorkOrderFilters.html" data-type="entity-link" >WorkOrderFilters</a>
                            </li>
                            <li class="link">
                                <a href="interfaces/WorkOrderHistoryItem.html" data-type="entity-link" >WorkOrderHistoryItem</a>
                            </li>
                        </ul>
                    </li>
                    <li class="chapter">
                        <div class="simple menu-toggler" data-bs-toggle="collapse" ${ isNormalMode ? 'data-bs-target="#miscellaneous-links"'
                            : 'data-bs-target="#xs-miscellaneous-links"' }>
                            <span class="icon ion-ios-cube"></span>
                            <span>Miscellaneous</span>
                            <span class="icon ion-ios-arrow-down"></span>
                        </div>
                        <ul class="links collapse " ${ isNormalMode ? 'id="miscellaneous-links"' : 'id="xs-miscellaneous-links"' }>
                            <li class="link">
                                <a href="miscellaneous/enumerations.html" data-type="entity-link">Enums</a>
                            </li>
                            <li class="link">
                                <a href="miscellaneous/typealiases.html" data-type="entity-link">Type aliases</a>
                            </li>
                            <li class="link">
                                <a href="miscellaneous/variables.html" data-type="entity-link">Variables</a>
                            </li>
                        </ul>
                    </li>
                        <li class="chapter">
                            <a data-type="chapter-link" href="routes.html"><span class="icon ion-ios-git-branch"></span>Routes</a>
                        </li>
                    <li class="chapter">
                        <a data-type="chapter-link" href="coverage.html"><span class="icon ion-ios-stats"></span>Documentation coverage</a>
                    </li>
                    <li class="divider"></li>
                    <li class="copyright">
                        Documentation generated using <a href="https://compodoc.app/" target="_blank" rel="noopener noreferrer">
                            <img data-src="images/compodoc-vectorise.png" class="img-responsive" data-type="compodoc-logo">
                        </a>
                    </li>
            </ul>
        </nav>
        `);
        this.innerHTML = tp.strings;
    }
});