# Bug Tracking — Change Over Control

| # | Módulo | Descrição | Resultado Ocorrido | Resultado Esperado | Prioridade | Status |
|---|--------|-----------|--------------------|--------------------|------------|--------|
| 01 | Frontend — Geral | Device service classifica desktop como tablet com threshold incorreto | Notebooks com 1366px de largura e touch recebem layout de tablet | Layout de desktop exibido corretamente | Alta | Aberto |
| 08 | Frontend — Geral | Threshold de detecção de tablet muito baixo (1366px) | Dispositivos com resolução 1366px tratados como tablet | Limite ajustado para 2560px | Alta | Aberto |
| 10 | Checklist — Validação | console.log expondo payload de aprovação em produção | Dados do checklist visíveis no DevTools do navegador | Nenhum log em produção | Média | Aberto |
| 11 | Checklist — Listagem | console.log expondo ações de ativar/desativar e edição | Dados de checklist visíveis no DevTools | Nenhum log em produção | Média | Aberto |
| 12 | Checklist — Cadastro | Placeholders "Máx. 200 caracteres" e "Ex.: 15" hardcoded em PT | Usuário em inglês vê texto em português nos campos do formulário | Placeholders traduzidos conforme idioma selecionado | Baixa | Corrigido |
| 13 | Checklist — Dashboard | Memory leak no listener de resize sem cleanup | Listener acumula a cada navegação para o dashboard | Listener removido ao destruir o componente | Média | Aberto |
| 14 | Notificações | Memory leak no listener de clique do dropdown sem ngOnDestroy | Listener acumula se o usuário navegar com o dropdown aberto | Listener removido ao destruir o componente | Média | Aberto |
| 15 | Auth — Guards | Dígito `2` solto na função `getFirstAccessibleRoute` | Código morto nunca executado (`): string {2`) | Função sem instrução extra | Baixa | Aberto |
| 16 | Support | console.log expondo payload completo do formulário de suporte | Dados do ticket visíveis no DevTools a cada submissão | Nenhum log em produção | Média | Aberto |
| 17 | Planejamento / Priorização | console.log dentro de computed `hasActiveFilters()` | Console polui continuamente a cada mudança de filtro | Nenhum log em produção | Alta | Aberto |
| 18 | Planejamento / Priorização | Título da página `[title]="'Work Orders'"` hardcoded sem tradução | Título fixo independente do idioma | Título traduzido conforme idioma selecionado | Média | Aberto |
| 19 | Produtos | Mensagem de erro de data hardcoded em PT (`"A data final não pode ser maior que hoje!"`) | Usuário em inglês vê mensagem de erro em português ao inserir data inválida | Mensagem traduzida conforme idioma selecionado | Alta | Aberto |
| 20 | Checklist — Execução (Próximos) | Toasts e coluna `currentLocation` com textos hardcoded em PT via websocket ("BOM Carregada", "Feeder List Gerado", "WF Gerada", "Em Separação", "Montagem Iniciada") | Usuário em inglês vê status e notificações em português quando W.O avança de etapa | Textos traduzidos conforme idioma | Alta | Aberto |
| 21 | Checklist — Execução | Fallback `"N/A"` hardcoded para departamento ausente na tela de execução | Usuário vê "N/A" (inglês) em vez de rótulo localizado quando departamento não está preenchido | Fallback traduzido ou omitido | Baixa | Ignorado |
| 22 | Checklist — Execução (Próximos) | `console.log('Sort changed:', sortEvent)` ativo ao ordenar a tabela | Dados de ordenação visíveis no DevTools a cada clique em coluna | Nenhum log em produção | Média | Aberto |
