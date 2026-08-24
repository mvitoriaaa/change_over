# Geração de Relatórios PDF

Este documento descreve como criar novos relatórios PDF usando a infraestrutura genérica do projeto.

---

## Visão Geral

Os serviços genéricos ficam em `service/pdf/` e o record de configuração em `records/`:

```
records/PdfReportConfig               → define cabeçalho, rodapé e logos (record imutável)
service/pdf/PdfAssetService           → imagens e gauge SVG como data URI base64
service/pdf/PdfGeneratorService       → Thymeleaf → XHTML → PDF (byte[])
service/pdf/PdfGenerationQueueService → fila de geração com concorrência controlada
```

Implementações existentes de relatório:

```
service/pdf/ChecklistPdfServiceV1     → relatório PDF V1 de operação de checklist
service/pdf/ChecklistPdfServiceV2     → relatório PDF V2 de operação de checklist (layout aprimorado)
```

Templates Thymeleaf:

```
templates/reports/pt/checklist-report-v1.html  → V1 — Português
templates/reports/en/checklist-report-v1.html  → V1 — Inglês
templates/reports/pt/checklist-report-v2.html  → V2 — Português
templates/reports/en/checklist-report-v2.html  → V2 — Inglês
```

Fluxo padrão de uma requisição:

```
Controller
  └─ PdfGenerationQueueService.submit(...)       ← controla concorrência
       └─ XxxPdfServiceVN.generateReport(id, lang, userFullName)
            ├─ [validar entidade no banco]
            ├─ [carregar dados via repositories]
            ├─ [montar DTO com gráficos inline e gauge SVG]
            ├─ PdfAssetService.generateGaugeSvg(...)           ← gauge opcional
            └─ PdfGeneratorService.generate(template, config, vars)
                 ├─ PdfAssetService.loadImageAsDataUri(logos)
                 ├─ TemplateEngine.process(...)   ← Thymeleaf
                 └─ PdfRendererBuilder (OpenHTMLtoPDF)
```

---

## Passo a Passo para Criar um Novo Relatório

### 1. Criar o DTO

Crie a classe em `dto/report/`. Use `@Data @Builder` (Lombok). Não herde de `PersistenceMetadata`. Inclua campos de data URI para cada gráfico que o template vai exibir.

```java
// dto/report/WorkOrderReportDTO.java
@Data
@Builder
public class WorkOrderReportDTO {
    private String       woSapNumber;
    private String       partNumber;
    private LocalDateTime issuedAt;
    private List<ItemReport> items;
    private String       rankingChartDataUri;  // preenchido pelo service, antes de gerar

    @Data
    @Builder
    public static class ItemReport {
        private String description;
        private long   quantity;
    }
}
```

---

### 2. Criar o Service Específico

Crie `WorkOrderPdfService` em `service/pdf/`. Anote com `@Transactional(readOnly = true)` para manter a sessão JPA aberta durante lazy loading.

**Suporte a idiomas:** escolha o template e o `PdfReportConfig` corretos com base no parâmetro `lang`.

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkOrderPdfService {

    private static final String TEMPLATE_PT = "reports/pt/work-order-report";
    private static final String TEMPLATE_EN = "reports/en/work-order-report";

    private final PdfGeneratorService pdfGeneratorService;
    private final PdfAssetService     pdfAssetService;
    private final WorkOrderRepository workOrderRepository;

    public byte[] generateReport(Long workOrderId, String lang) throws IOException {
        boolean isPt = "pt-BR".equals(lang);

        // 1. Carregar e validar dados
        WorkOrder workOrder = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("WorkOrder não encontrada: " + workOrderId));

        // 2. Montar DTO
        WorkOrderReportDTO dto = buildReportDTO(workOrder, isPt);

        // 3. Gráficos inline (popular o DTO com listas de BarItem; o template monta as barras)
        //    Exemplo: dto.setRankingBars(buildBarItems(dto.getItems(), maxValue));
        //    Ver ChecklistPdfServiceV1/V2 para referência de implementação.

        // 4. Config de layout e geração do PDF
        PdfReportConfig config = isPt
                ? PdfReportConfig.workOrderDefault()
                : PdfReportConfig.workOrderDefaultEn();
        return pdfGeneratorService.generate(
                isPt ? TEMPLATE_PT : TEMPLATE_EN,
                config,
                Map.of("report", dto));
    }

    private WorkOrderReportDTO buildReportDTO(WorkOrder wo, boolean isPt) {
        ZoneId manaus = ZoneId.of("America/Manaus");
        return WorkOrderReportDTO.builder()
                .woSapNumber(wo.getWoSapNumber())
                .partNumber(wo.getPartNumber())
                .issuedAt(LocalDateTime.now(manaus))
                .items(buildItemReports(wo))
                .build();
    }

    private List<WorkOrderReportDTO.ItemReport> buildItemReports(WorkOrder wo) {
        // ... mapeamento dos itens
    }
}
```

---

### 3. Adicionar Factory Methods no PdfReportConfig

Abra `records/PdfReportConfig.java` e adicione dois factory methods (um por idioma). Os campos `headerTitle`, `headerSubtitle` e `footerLeftText` devem ser traduzidos.

```java
public static PdfReportConfig workOrderDefault() {
    return new PdfReportConfig(
            "Relatório de Ordem de Produção",
            "Work Order — Detalhamento",
            "©CHANGE OVER CONTROL ©2026 Hon Hai Precision Industry Co. All rights reserved",
            "",
            "static/images/changeover_logo.png",
            "static/images/foxconn_logo.png",
            true,
            "portrait"
    );
}

public static PdfReportConfig workOrderDefaultEn() {
    return new PdfReportConfig(
            "Production Order Report",
            "Work Order — Details",
            "©CHANGE OVER CONTROL ©2026 Hon Hai Precision Industry Co. All rights reserved",
            "",
            "static/images/changeover_logo.png",
            "static/images/foxconn_logo.png",
            true,
            "portrait"
    );
}
```

Parâmetros do record:

| Campo                    | Tipo      | Descrição                                         |
|--------------------------|-----------|---------------------------------------------------|
| `headerTitle`            | `String`  | Título principal do cabeçalho                     |
| `headerSubtitle`         | `String`  | Subtítulo abaixo do título                        |
| `footerLeftText`         | `String`  | Texto do `@bottom-left` (copyright, nome do sistema) |
| `footerRightText`        | `String`  | Legado — não exibido nos templates atuais (número de página vem via `counter(page)` no CSS) |
| `logoClasspath`          | `String`  | Caminho classpath da logo principal               |
| `secondaryLogoClasspath` | `String`  | Logo secundária (`null` = não exibir)             |
| `showPageNumbers`        | `boolean` | Reservado para numeração futura                   |
| `orientation`            | `String`  | `"portrait"` ou `"landscape"`                    |

---

### 4. Criar os Templates Thymeleaf

Crie **dois arquivos** (um por idioma) seguindo a convenção de diretórios do projeto:

```
src/main/resources/templates/reports/
├── pt/
│   └── work-order-report.html   ← português
└── en/
    └── work-order-report.html   ← inglês
```

O `PdfGeneratorService` injeta automaticamente no contexto do template:

| Variável                    | Tipo              | Conteúdo                                          |
|-----------------------------|-------------------|---------------------------------------------------|
| `${config}`                 | `PdfReportConfig` | Instância criada no service                       |
| `${config.headerTitle()}`   | `String`          | Título do cabeçalho                               |
| `${config.headerSubtitle()}`| `String`          | Subtítulo do cabeçalho                            |
| `${config.footerLeftText()}`| `String`          | Texto esquerdo do rodapé                          |
| `${config.footerRightText()}`| `String`         | Texto direito do rodapé                           |
| `${logoDataUri}`            | `String`          | Logo principal em base64                          |
| `${secondaryLogoDataUri}`   | `String`          | Logo secundária em base64 (ausente se null)       |
| `${report}`                 | seu DTO           | Passado via `Map.of("report", dto)`               |

**Estrutura base do template** — copie e adapte a partir de `pt/checklist-report-v1.html` ou `pt/checklist-report-v2.html`:

> **Rodapé e texto lateral:** o padrão do projeto usa **CSS Running Elements** (não `position: fixed`). O `#page-footer` e o `#page-side-text` devem ser os **primeiros filhos do `<body>`** — o OpenHTMLtoPDF só aplica o running element a partir da página em que o encontra no fluxo do documento.

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="pt-BR">
<head>
    <meta charset="UTF-8"/>
    <style>
        @page {
            size: A4 portrait;
            margin: 12mm 12mm 14mm 12mm;
            @bottom-left {
                content: element(footer);
                vertical-align: top;
            }
            @bottom-right {
                content: "Página " counter(page);
                font-family: Arial, Helvetica, sans-serif;
                font-size: 8px;
                color: #555;
                vertical-align: top;
                border-top: 2px solid #1a3a5c;
                padding-top: 4px;
            }
            @right-middle {
                content: element(sideText);
            }
        }
        #page-footer {
            position: running(footer);
            font-family: Arial, Helvetica, sans-serif;
            font-size: 8px;
            color: #555;
            border-top: 2px solid #1a3a5c;
            padding-top: 4px;
        }
        #page-side-text {
            position: running(sideText);
            font-family: Arial, Helvetica, sans-serif;
            font-size: 7px;
            color: #999;
            white-space: nowrap;
            writing-mode: vertical-rl;
            transform: rotate(180deg);
        }
    </style>
</head>
<body style="font-family: Arial, Helvetica, sans-serif; font-size: 10px; color: #222;
             background: #fff; margin: 0; padding: 0; box-sizing: border-box;">

<!-- Running elements: DEVEM ser os primeiros filhos do body -->
<div id="page-footer">
    <span th:text="${config.footerLeftText()}">©CHANGE OVER CONTROL ©2026 Hon Hai Precision Industry Co. All rights reserved</span>
</div>
<div id="page-side-text">DOCUMENTO CONFIDENCIAL &nbsp;&bull;&nbsp; Emitido em: <strong th:text="${report.issuedAt != null ? #temporals.format(report.issuedAt, 'dd/MM/yyyy HH:mm') : '—'}">—</strong></div>

<!-- CABEÇALHO -->
<div style="display: table; width: 100%; border-bottom: 3px solid #1a3a5c;
            padding-bottom: 8px; margin-bottom: 14px;">
    <div style="display: table-cell; vertical-align: middle; text-align: left;">
        <img th:if="${secondaryLogoDataUri}" th:src="${secondaryLogoDataUri}"
             alt="Logo secundária" style="height: 32px; width: auto; vertical-align: middle;"/>
        <div th:if="${secondaryLogoDataUri}"
             style="display: inline-block; width: 1px; height: 34px; background: #c0c0c0;
                    margin: 0 6px; vertical-align: middle;"></div>
        <img th:src="${logoDataUri}" alt="Logo"
             style="height: 24px; width: auto; vertical-align: middle;"/>
    </div>
    <div style="display: table-cell; vertical-align: middle; text-align: right;">
        <h1 th:text="${config.headerTitle()}"
            style="font-size: 14px; font-weight: bold; color: #1a3a5c; margin: 0;"></h1>
        <h2 th:text="${config.headerSubtitle()}"
            style="font-size: 10px; font-weight: normal; color: #555; margin: 0;"></h2>
    </div>
</div>

<!-- SEÇÃO DE CONTEÚDO -->
<div style="margin-bottom: 14px;">
    <div style="font-size: 11px; font-weight: bold; color: #fff; background: #1a3a5c;
                padding: 4px 8px; margin-bottom: 6px;">Informações da Ordem</div>
    <table style="width: 100%; border-collapse: collapse; font-size: 9px;">
        <tr>
            <td style="padding: 3px 6px; border: 1px solid #d1d9e0; font-weight: bold;
                       background: #e8f0f7; color: #1a3a5c; width: 16%;">WO Sap Number</td>
            <td th:text="${report.woSapNumber}"
                style="padding: 3px 6px; border: 1px solid #d1d9e0; width: 17%;">—</td>
            <td style="padding: 3px 6px; border: 1px solid #d1d9e0; font-weight: bold;
                       background: #e8f0f7; color: #1a3a5c; width: 16%;">Part Number</td>
            <td th:text="${report.partNumber}"
                style="padding: 3px 6px; border: 1px solid #d1d9e0; width: 17%;">—</td>
        </tr>
    </table>
</div>

<!-- GRÁFICO (condicional — título e gráfico agrupados para não separar em páginas) -->
<div th:if="${report.rankingChartDataUri != null}" style="margin-bottom: 14px;">
    <div style="page-break-inside: avoid;">
        <div style="font-size: 11px; font-weight: bold; color: #fff; background: #1a3a5c;
                    padding: 4px 8px; margin-bottom: 6px;">Distribuição por Item</div>
        <div style="text-align: center; margin-bottom: 8px;">
            <img th:src="${report.rankingChartDataUri}" alt="Gráfico"
                 style="width: 100%; height: auto;"/>
        </div>
    </div>
</div>

<!-- TABELA DE ITENS -->
<div style="margin-bottom: 14px;">
    <div style="font-size: 11px; font-weight: bold; color: #fff; background: #1a3a5c;
                padding: 4px 8px; margin-bottom: 6px;">Itens</div>
    <table style="width: 100%; border-collapse: collapse; font-size: 8px;">
        <thead style="page-break-after: avoid;">
        <tr>
            <th style="background: #2c5282; color: #fff; padding: 4px 6px;
                       text-align: left; border: 1px solid #1a3a5c;">Descrição</th>
            <th style="background: #2c5282; color: #fff; padding: 4px 6px;
                       text-align: center; border: 1px solid #1a3a5c;">Quantidade</th>
        </tr>
        </thead>
        <tbody>
        <tr th:each="item, stat : ${report.items}" style="page-break-inside: avoid;">
            <td th:text="${item.description}"
                th:style="'padding: 3px 6px; border: 1px solid #d1d9e0; background:'
                          + (${stat.even} ? '#f4f7fb' : '#ffffff')">—</td>
            <td th:text="${item.quantity}"
                th:style="'padding: 3px 6px; border: 1px solid #d1d9e0; text-align: center; background:'
                          + (${stat.even} ? '#f4f7fb' : '#ffffff')">0</td>
        </tr>
        <tr th:if="${report.items.isEmpty()}">
            <td colspan="2" style="text-align: center; color: #888;
                                   padding: 3px 6px; border: 1px solid #d1d9e0;">
                Nenhum item registrado
            </td>
        </tr>
        </tbody>
    </table>
</div>

</body>
</html>
```

**Regras do template:**
- Todo CSS deve ser **inline** (`style="..."`). O OpenHTMLtoPDF não aplica folhas de estilo externas.
- Imagens externas não funcionam — use sempre `th:src="${dataUri}"` com data URI.
- Use apenas `Arial`, `Helvetica` ou `sans-serif` genérico. Fontes externas não são suportadas.
- Para evitar que o cabeçalho de uma tabela apareça sozinho (sem linhas), adicione `page-break-after: avoid` no `<thead>`.
- Para manter título + gráfico na mesma página, envolva ambos em um `<div style="page-break-inside: avoid;">`.
- Para manter linhas de tabela inteiras, adicione `page-break-inside: avoid` em cada `<tr>`. **Não use `break-inside`** — o OpenHTMLtoPDF não reconhece a propriedade CSS3 e gera warnings no log.
- Thymeleaf: `th:if`, `th:unless`, `th:each`, `th:text`, `th:style`, `#temporals.format()`, `#numbers.formatDecimal()` e `#numbers.formatInteger()` funcionam normalmente.

---

### 5. Adicionar o Endpoint no Controller

No controller do módulo, injete `WorkOrderPdfService`, `PdfGenerationQueueService` e `UserService`. A fila é **compartilhada** por todos os relatórios do sistema.

O idioma é obtido a partir da configuração do usuário logado via `userService.findSelfUser().getDefaultLanguage()` — não é um parâmetro da requisição.

> **Atenção — SecurityContext e pool de threads:** o `PdfGenerationQueueService` executa lambdas em threads separadas. O `SecurityContextHolder` usa `ThreadLocal` por padrão e **não é propagado** para threads do pool. Qualquer dado do usuário autenticado (nome, idioma, etc.) deve ser resolvido **no thread da requisição** (controller), antes de submeter ao pool, e passado como parâmetro explícito ao service.

```java
@PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PLANNING_PRIORITIZATION', ...)")
@GetMapping("/{id}/report")
public ResponseEntity<byte[]> getWorkOrderReport(@PathVariable Long id) {
    // Resolver dados do usuário AQUI (thread da requisição, SecurityContext disponível)
    UserDTO.Response currentUser = userService.findSelfUser();
    String lang = currentUser.getDefaultLanguage();
    // Se o service precisar do nome do emissor, passe como parâmetro:
    // () -> workOrderPdfService.generateReport(id, lang, currentUser.getFullName())
    byte[] pdf = pdfGenerationQueueService.submit(
            () -> workOrderPdfService.generateReport(id, lang));

    return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"work-order-report-" + id + ".pdf\"")
            .body(pdf);
}
```

Adicione o método na interface `IWorkOrderController` com as anotações Swagger:

```java
@Operation(summary = "Gera relatório PDF da ordem de produção")
@ApiResponse(responseCode = "200", content = @Content(mediaType = "application/pdf"))
@ApiResponse(responseCode = "403", description = "Operação não finalizada")
@ApiResponse(responseCode = "503", description = "Servidor ocupado — tente novamente")
@GetMapping("/{id}/report")
ResponseEntity<byte[]> getWorkOrderReport(@PathVariable Long id);
```

---

## Referência dos Serviços Genéricos

### PdfAssetService

**Imagens estáticas do classpath:**

```java
// Converte imagem para data URI base64
// Suporta .png, .jpg/.jpeg, .svg
String uri = pdfAssetService.loadImageAsDataUri("static/images/minha-logo.png");
// Resultado: "data:image/png;base64,iVBORw0KGgo..."
```

**Gráficos de barras:** os templates V1 e V2 usam **gráficos inline em HTML/CSS** diretamente no Thymeleaf (sem biblioteca de charts). O service popula o DTO com listas de `BarItem` (label, valor, percentual de largura e rótulo formatado), ticks do eixo X e o valor máximo — o template monta as barras com `<div>` estilizados. Não usar `generateBarChartAsDataUri` (método removido).

**Gauge SVG:**

```java
// Gera um gauge semicircular tricolor como string SVG pronta para th:utext
String gaugeSvg = pdfAssetService.generateGaugeSvg(totalTimeMinutes);
dto.setGaugeSvg(gaugeSvg);
```

No template, injete com `th:utext` (sem escapamento):
```html
<div th:if="${report.gaugeSvg != null}" th:utext="${report.gaugeSvg}"></div>
```

- Zonas: verde 0–4h, amarelo 4–6h, vermelho 6–8h.
- Texto central: `"Xh Ymin"` se ≤ 240 min; `"-Xh Ymin"` (vermelho) se acima do padrão.
- Legenda de cores incluída no SVG — não é necessário HTML adicional.
- **Requer `openhtmltopdf-svg-support` no `pom.xml`** e `builder.useSVGDrawer(new BatikSVGDrawer())` em `PdfGeneratorService`.

### PdfGeneratorService

```java
// Renderiza template Thymeleaf e converte para PDF
byte[] pdf = pdfGeneratorService.generate(
    "reports/pt/meu-template",      // caminho do template (sem .html)
    config,                         // PdfReportConfig
    Map.of(
        "report", meuDTO,           // variável principal (acessada como ${report} no template)
        "extra",  outroObjeto       // variáveis adicionais (opcional)
    )
);
```

Internamente, o `PdfGeneratorService` converte o HTML5 produzido pelo Thymeleaf para XHTML válido via Jsoup antes de passar ao OpenHTMLtoPDF. Isso resolve incompatibilidades com `&` em atributos e tags não fechadas.

### PdfGenerationQueueService

```java
// Submete tarefa à fila e bloqueia até o resultado
// Lança PdfQueueFullException (→ HTTP 503) se a fila estiver lotada
byte[] pdf = pdfGenerationQueueService.submit(() -> meuPdfService.generateReport(id, lang));
```

**Configuração da fila** (`application.properties`):
```properties
app.pdf.max-concurrent-generations=1   # gerações em paralelo (aumentar conforme hardware)
app.pdf.queue-capacity=20              # máximo de requisições aguardando
```

O `PdfQueueFullException` já está mapeado para HTTP 503 no `GlobalApiExceptionHandler`.

---

## Dicas e Armadilhas

| Situação | O que fazer |
|----------|-------------|
| Lazy loading fora de transação | Anote o service com `@Transactional(readOnly = true)` |
| Imagem não aparece no PDF | Nunca use URL HTTP no template; use sempre `loadImageAsDataUri()` |
| Fonte não reconhecida | Use apenas `Arial`, `Helvetica` ou `sans-serif` genérico |
| Template não encontrado | Arquivo deve estar em `src/main/resources/templates/reports/pt/` (ou `/en/`) |
| Gráfico inline sem dados | O container do gráfico sempre é renderizado; use `th:if` apenas na tabela de detalhe abaixo do gráfico. Exiba um estado skeleton (5 linhas tracejadas + mensagem centrada) quando a lista de barras estiver vazia |
| SVG do gauge não aparece | Verifique se `openhtmltopdf-svg-support` está no `pom.xml` e `BatikSVGDrawer` está configurado em `PdfGeneratorService`; use `th:utext` (não `th:text`) para injetar o SVG |
| Header de tabela isolado numa página | Adicione `page-break-after: avoid` no elemento `<thead>` |
| Título separado do gráfico em páginas diferentes | Envolva ambos em `<div style="page-break-inside: avoid;">` |
| Produto cartesiano em JPA (múltiplos JOIN FETCH) | Separe em queries distintas no repository |
| Entidade com status inválido para relatório | Lance `ForbiddenOperationException` antes de montar o DTO |
| PDF em branco / sem conteúdo | Verifique se o template está processando o DTO correto com `${report}` |
| `position: fixed` no rodapé | **Não usar** — no OpenHTMLtoPDF, `fixed` posiciona o elemento na área de conteúdo (dentro das margens), sobrepõe o texto e não repete em todas as páginas. Use CSS Running Elements: `position: running(footer)` + `@page { @bottom-left { content: element(footer); } }` |
| Running element aparece só na última página | O `<div>` com `position: running()` deve ser o **primeiro filho do `<body>`** — o OpenHTMLtoPDF só aplica o running element a partir da página em que o encontra no fluxo do documento |
| Número de página no template HTML | Não usar HTML/Thymeleaf para page numbers — usar `@bottom-right { content: "Página " counter(page); }` diretamente no CSS `@page` |
| `SecurityContextHolder` null no pool de threads | O `PdfGenerationQueueService` executa em threads separadas; o `SecurityContextHolder` (ThreadLocal) não é propagado. Resolver nome, idioma e qualquer dado do usuário no thread da requisição (controller) e passar como parâmetro explícito ao service |
| `break-inside: avoid` ignorado | OpenHTMLtoPDF não reconhece a propriedade CSS3 `break-inside`. Usar apenas a propriedade legada `page-break-inside: avoid` |
