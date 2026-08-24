package com.foxconn.smtchangeover.service.pdf;

import com.foxconn.smtchangeover.dto.dashboard.*;
import com.foxconn.smtchangeover.records.ChecklistDashboardFilterParams;
import com.foxconn.smtchangeover.records.PdfReportConfig;
import com.foxconn.smtchangeover.service.ChecklistDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChecklistDashboardPdfService {

    private static final String TEMPLATE_PT = "reports/pt/checklist-dashboard-report";
    private static final String TEMPLATE_EN = "reports/en/checklist-dashboard-report";
    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");
    private static final DateTimeFormatter DATE_FMT_PT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_FMT_EN = DateTimeFormatter.ofPattern("MM/dd/yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Layout constants shared by both chart renderers — kept in sync with the ECharts
    // options in checklist-dashboard.ts (bar colors, chart height, axis interval picking).
    private static final int CHART_HEIGHT_PX = 140;
    private static final int AXIS_GUTTER_PX = 26;
    private static final String COLOR_ON_TIME = "#0077ff";
    private static final String COLOR_LATE = "#e53935";
    private static final String COLOR_REFERENCE = "#ff9800";
    // Largura máxima das barras — equivalente ao barMaxWidth:32 do ECharts no frontend,
    // escalado para o chart menor do PDF (sem isso as barras esticavam até preencher a coluna).
    // Usada tanto no gráfico de tempo de execução quanto, em pares, no de contagem — mesma
    // largura de barra nos dois gráficos.
    private static final int BAR_MAX_WIDTH_PX = 22;
    // Equivalente ao barMinHeight:3 do ECharts — mesmo com valor 0, mostra uma barrinha mínima
    // só para indicar onde a barra estaria.
    private static final int MIN_BAR_HEIGHT_PX = 2;

    private final PdfGeneratorService pdfGeneratorService;
    private final ChecklistDashboardService dashboardService;

    public byte[] generateReport(ChecklistDashboardFilterParams params,
                                  String sortBy,
                                  List<String> rankBy,
                                  String lang,
                                  String issuedByRegistration,
                                  String chartMode) throws IOException {
        boolean isPt = "pt-BR".equals(lang);

        ChecklistDashboardSummaryDTO summary = dashboardService.getSummary(params);
        // Mesmo padrão do select "Agrupar por" no dashboard (checklist-dashboard.ts): "Sem agrupamento".
        List<ChecklistDashboardTimeSeriesDTO> timeSeries = dashboardService.getTimeSeries(params, "NONE");
        List<ChecklistDashboardRankingSectionDTO> rankingSections =
                dashboardService.getRankingSections(params, sortBy, rankBy);
        List<ChecklistDashboardOperationRowDTO> operations =
                dashboardService.getOperations(params, sortBy, PageRequest.of(0, 50)).getContent();

        List<ChecklistDashboardRankingSectionDTO> localizedSections = rankingSections.stream()
                .map(s -> ChecklistDashboardRankingSectionDTO.builder()
                        .title(rankingGroupLabel(s.getGroupType(), isPt) + " — Ranking")
                        .groupType(s.getGroupType())
                        .entries(s.getEntries())
                        .maxRankingDelay(s.getMaxRankingDelay())
                        .build())
                .collect(Collectors.toList());

        // Apenas o gráfico do modo selecionado no dashboard no momento da geração vai para o PDF.
        int sdMinutes = (int) Math.round(params.standardDurationHours() * 60);
        boolean isCountMode = "count".equals(chartMode);
        String timeChartHtml = isCountMode ? null : generateTimeChartHtml(timeSeries, sdMinutes, isPt);
        String countChartHtml = isCountMode ? generateCountChartHtml(timeSeries, isPt) : null;

        ChecklistDashboardReportDTO report = ChecklistDashboardReportDTO.builder()
                .filterDescription(buildFilterDescription(params, isPt))
                .issuedByRegistration(issuedByRegistration)
                .issuedAt(LocalDateTime.now(MANAUS_ZONE))
                .issuedAtFormatted(LocalDateTime.now(MANAUS_ZONE).format(DT_FMT))
                .summary(summary)
                .rankingSections(localizedSections)
                .operations(operations)
                .periodLabel(buildPeriodLabel(params, isPt))
                .avgExecutionFormatted(formatMinutes(summary.getAvgExecutionMinutes()))
                .timeChartHtml(timeChartHtml)
                .countChartHtml(countChartHtml)
                .standardDurationMinutes(sdMinutes)
                .build();

        PdfReportConfig config = isPt
                ? PdfReportConfig.checklistDashboardDefault()
                : PdfReportConfig.checklistDashboardDefaultEn();

        return pdfGeneratorService.generate(
                isPt ? TEMPLATE_PT : TEMPLATE_EN,
                config,
                Map.of("report", report)
        );
    }

    private String rankingGroupLabel(String groupType, boolean isPt) {
        return switch (groupType == null ? "" : groupType) {
            case "PART_NUMBER" -> "Part Number";
            case "DEPARTMENT" -> isPt ? "Departamento" : "Department";
            default -> isPt ? "Linha SMT" : "SMT Line";
        };
    }

    // ── Chart 1: Tempo de Execução (bars colored by on-time/late + linha de duração padrão) ──
    // Espelha o modo 'time' do gráfico ECharts do dashboard (checklist-dashboard.ts).

    private String generateTimeChartHtml(List<ChecklistDashboardTimeSeriesDTO> series,
                                          int standardDurationMinutes, boolean isPt) {
        if (series == null || series.isEmpty()) return "";

        double refHours = standardDurationMinutes / 60.0;
        double maxAvgHours = series.stream()
                .mapToDouble(d -> d.getAvgMinutes() / 60.0).max().orElse(0.0);
        // Mesma fórmula do frontend: ponto mais alto do gráfico é a barra mais alta OU a linha
        // de duração padrão, o que for maior. No máximo uma linha de grade acima desse ponto —
        // sempre o próximo múltiplo do intervalo estritamente maior (floor+1 garante isso mesmo
        // quando o ponto já cai exatamente em cima de um múltiplo).
        double highestPoint = Math.max(maxAvgHours, refHours);
        double interval = computeAxisInterval(Math.max(highestPoint, 1));
        double yMax = (Math.floor(highestPoint / interval) + 1) * interval;

        int n = series.size();
        int refTopPx = clampPx((int) Math.round((1.0 - refHours / yMax) * CHART_HEIGHT_PX));
        int labelStep = labelStep(n);

        String onTimeLbl = isPt ? "Dentro do prazo" : "On time";
        String lateLbl = isPt ? "Com atraso" : "Delayed";
        String durationFmt = formatMinutes(standardDurationMinutes);
        String refLbl = isPt ? "Duração Padrão" : "Standard Duration";

        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"width:100%;margin-top:20px;font-family:Arial,Helvetica,sans-serif;font-size:10px;color:#333;\">");


        sb.append("<div style=\"position:relative;z-index:0;width:100%;box-sizing:border-box;padding-left:")
          .append(AXIS_GUTTER_PX).append("px;\">");


        appendYAxisGrid(sb, yMax, interval, v -> ((long) v) + "h", refHours);
        appendXAxisLine(sb, v -> ((long) v) + "h");


        // Linha tracejada da duração padrão. Segmentos <div> com "left" em pixel absoluto — dá
        // controle independente de espessura (height de cada segmento) e do padrão de traço/vão
        // (largura do segmento + step), ao contrário de border-style:dashed. Agora que a real
        // causa da linha sumindo estava na largura do rótulo das barras (já corrigida), essa
        // técnica deve funcionar corretamente.
        appendDashedLine(sb, refTopPx, COLOR_REFERENCE);
        sb.append("<div style=\"position:absolute;z-index:2;top:").append(Math.max(0, refTopPx - 9))
          .append("px;right:2px;font-size:7px;color:").append(COLOR_REFERENCE)
          .append(";background-color:#fff;white-space:nowrap;\">")
          .append(escapeHtml(durationFmt)).append("</div>");

        // Bars — uma única camada (wrapper posicionado envolvendo a tabela inteira).
        sb.append("<div style=\"position:relative;z-index:5;\">");
        sb.append("<table style=\"width:100%;height:").append(CHART_HEIGHT_PX)
          .append("px;border-collapse:collapse;table-layout:fixed;\">")
          .append("<tr style=\"vertical-align:bottom;height:").append(CHART_HEIGHT_PX).append("px;\">");

        for (int i = 0; i < n; i++) {
            ChecklistDashboardTimeSeriesDTO d = series.get(i);
            double avgHours = d.getAvgMinutes() / 60.0;
            int barH = (int) Math.round(avgHours / yMax * CHART_HEIGHT_PX);
            if (barH == 0 && d.getAvgMinutes() > 0) barH = 2;
            barH = Math.min(barH, CHART_HEIGHT_PX);
            boolean isLate = d.getAvgMinutes() > standardDurationMinutes;
            String color = isLate ? COLOR_LATE : COLOR_ON_TIME;
            String durLabel = d.getAvgMinutes() > 0 ? formatMinutes(d.getAvgMinutes()) : "";

            // border/background explícitos: o <style> global do relatório define "td { border-bottom:
            // 1px solid #eee }" para as tabelas de dados, e essa regra vazava para as células do gráfico.
            sb.append("<td style=\"vertical-align:bottom;padding:0 2px;text-align:center;")
              .append("border-bottom:none;background-color:transparent;\">");
            if (barH > 0) {
                if (!durLabel.isEmpty()) {

                    sb.append("<div style=\"width:44px;margin:0 auto;overflow:hidden;text-align:center;font-size:7px;line-height:1;\">")
                      .append("<span style=\"color:#555;background-color:#fff;white-space:nowrap;padding:0;margin:0;\">")
                      .append(escapeHtml(durLabel)).append("</span></div>");
                }
                sb.append("<div style=\"width:").append(BAR_MAX_WIDTH_PX).append("px;height:").append(barH)
                  .append("px;margin:0 auto;background-color:").append(color)
                  .append(";border-radius:4px 4px 0 0;\"></div>");
            }
            sb.append("</td>");
        }
        sb.append("</tr></table>");
        sb.append("</div>"); // bars wrapper (única camada à frente das linhas)

        sb.append("</div>"); // chart area

        appendXAxisLabels(sb, series, labelStep, isPt);

        // Legenda — mesma ordem e estilo do frontend: dentro do prazo, com atraso, duração padrão.
        sb.append("<div style=\"text-align:center;margin-top:8px;\">");
        appendLegendSwatch(sb, COLOR_ON_TIME, onTimeLbl, 12, true);
        appendLegendSwatch(sb, COLOR_LATE, lateLbl, 12, true);
        appendLegendSwatch(sb, COLOR_REFERENCE, refLbl, 2, false);
        sb.append("</div>");

        sb.append("</div>"); // root
        return sb.toString();
    }

    // ── Chart 2: Contagem (operações totais x com atraso, barras lado a lado) ──
    // Espelha o modo 'count' do gráfico ECharts do dashboard.

    private String generateCountChartHtml(List<ChecklistDashboardTimeSeriesDTO> series, boolean isPt) {
        if (series == null || series.isEmpty()) return "";

        long maxCount = series.stream().mapToLong(ChecklistDashboardTimeSeriesDTO::getOperationCount)
                .max().orElse(0L);
        // Igual ao frontend (yAxis sem "max" explícito, só minInterval:1) — o teto do eixo é o
        // próprio valor máximo dos dados, sem folga extra, só arredondado pro próximo tick.
        double yMaxRaw = Math.max(maxCount, 1);
        double interval = computeAxisInterval(yMaxRaw);
        double yMax = Math.ceil(yMaxRaw / interval) * interval;

        int n = series.size();
        int labelStep = labelStep(n);

        String opsLbl = isPt ? "Operações" : "Operations";
        String lateLbl = isPt ? "Com Atraso" : "Delayed";

        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"width:100%;margin-top:20px;font-family:Arial,Helvetica,sans-serif;font-size:10px;color:#333;\">");

        // Sem overflow:hidden aqui de propósito: nenhum elemento interno precisa mais de recorte
        // (não há mais <svg>/<div> com largura exagerada) e o overflow:hidden parecia recortar a
        // linha tracejada de forma inconsistente — só até onde havia conteúdo opaco (barras) já
        // pintado, cortando a linha mais cedo nas colunas com barra curta/sem atraso.
        sb.append("<div style=\"position:relative;z-index:0;width:100%;box-sizing:border-box;padding-left:")
          .append(AXIS_GUTTER_PX).append("px;\">");

        appendYAxisGrid(sb, yMax, interval, v -> String.valueOf((long) v), null);
        appendXAxisLine(sb, v -> String.valueOf((long) v));

        // Bars — uma única camada (wrapper posicionado envolvendo a tabela inteira), consistente
        // com o gráfico de tempo de execução.
        sb.append("<div style=\"position:relative;z-index:5;\">");
        sb.append("<table style=\"width:100%;height:").append(CHART_HEIGHT_PX)
          .append("px;border-collapse:collapse;table-layout:fixed;\">")
          .append("<tr style=\"vertical-align:bottom;height:").append(CHART_HEIGHT_PX).append("px;\">");

        for (int i = 0; i < n; i++) {
            ChecklistDashboardTimeSeriesDTO d = series.get(i);
            // Mesmo efeito do barMinHeight:3 do ECharts no frontend: todo valor (inclusive 0)
            // desenha uma barrinha mínima, só para indicar onde a barra estaria.
            int barH1 = Math.max((int) Math.round(d.getOperationCount() / yMax * CHART_HEIGHT_PX), MIN_BAR_HEIGHT_PX);
            int barH2 = Math.max((int) Math.round(d.getLateCount() / yMax * CHART_HEIGHT_PX), MIN_BAR_HEIGHT_PX);
            barH1 = Math.min(barH1, CHART_HEIGHT_PX);
            barH2 = Math.min(barH2, CHART_HEIGHT_PX);

                  int pairWidth = BAR_MAX_WIDTH_PX * 2 + 2;
            sb.append("<td style=\"vertical-align:bottom;padding:0 2px;border-bottom:none;background-color:transparent;\">");
            sb.append("<table style=\"width:").append(pairWidth)
              .append("px;margin:0 auto;border-collapse:collapse;\"><tr style=\"vertical-align:bottom;\">");
            sb.append("<td style=\"width:").append(BAR_MAX_WIDTH_PX)
              .append("px;padding:0;border-bottom:none;background-color:transparent;\">")
              .append("<div style=\"height:").append(barH1)
              .append("px;background-color:").append(COLOR_ON_TIME).append(";border-radius:3px 3px 0 0;\"></div>")
              .append("</td>");
            sb.append("<td style=\"width:").append(BAR_MAX_WIDTH_PX)
              .append("px;padding:0 0 0 2px;border-bottom:none;background-color:transparent;\">")
              .append("<div style=\"height:").append(barH2)
              .append("px;background-color:").append(COLOR_LATE).append(";border-radius:3px 3px 0 0;\"></div>")
              .append("</td>");
            sb.append("</tr></table>"); // pair
            sb.append("</td>");
        }
        sb.append("</tr></table>");
        sb.append("</div>"); // bars wrapper

        sb.append("</div>"); // chart area

        appendXAxisLabels(sb, series, labelStep, isPt);

        sb.append("<div style=\"text-align:center;margin-top:8px;\">");
        appendLegendSwatch(sb, COLOR_ON_TIME, opsLbl, 12, true);
        appendLegendSwatch(sb, COLOR_LATE, lateLbl, 12, true);
        sb.append("</div>");

        sb.append("</div>"); // root
        return sb.toString();
    }

    // ── Renderização compartilhada (eixo Y, eixo X, legenda) ──────────────────

    /** Espaçamento "bonito" entre linhas do eixo Y — mesmo algoritmo de computeYAxisInterval no frontend. */
    private double computeAxisInterval(double yMax) {
        double[] candidates = {1, 2, 3, 4, 6, 8, 12, 24};
        for (double step : candidates) {
            if (yMax / step <= 6) return step;
        }
        return Math.ceil(yMax / 6);
    }

    private int clampPx(int px) {
        return Math.max(0, Math.min(CHART_HEIGHT_PX - 2, px));
    }

    private int labelStep(int n) {
        return n > 20 ? 5 : n > 12 ? 3 : n > 8 ? 2 : 1;
    }

    /** Linha tracejada (duração padrão) como pequenos <div> com "left" em pixel absoluto — dá
     * controle independente de espessura (height) e do padrão de traço/vão (largura + step),
     * ao contrário de border-style:dashed. */
    private void appendDashedLine(StringBuilder sb, int topPx, String color) {
        final int dash = 5, gap = 3, step = dash + gap;
        // ~677px úteis (largura de conteúdo A4 menos as margens de 12mm e o AXIS_GUTTER_PX) / 8px
        // por segmento, com folga.
        final int segments = 90;
        for (int i = 0; i < segments; i++) {
            sb.append("<div style=\"position:absolute;z-index:2;left:").append(AXIS_GUTTER_PX + i * step)
              .append("px;top:").append(topPx).append("px;width:").append(dash)
              .append("px;height:0.75px;background-color:").append(color).append(";\"></div>");
        }
    }

    /** Linha de base do eixo X (0h/0) + o rótulo "0" do eixo Y, que faltava — a grade em
     * appendYAxisGrid só desenha a partir de 1×interval. Um pouco mais visível que as linhas
     * de grade — z-index abaixo das barras para não ficar por cima delas. */
    private void appendXAxisLine(StringBuilder sb, DoubleFunction<String> tickLabelFormatter) {
        sb.append("<div style=\"position:absolute;z-index:1;left:").append(AXIS_GUTTER_PX)
          .append("px;right:0;top:").append(CHART_HEIGHT_PX - 1)
          .append("px;height:0.5px;background-color:#000;\"></div>");
        sb.append("<div style=\"position:absolute;z-index:1;left:0;top:").append(CHART_HEIGHT_PX - 8)
          .append("px;width:").append(AXIS_GUTTER_PX - 4)
          .append("px;text-align:right;font-size:7px;color:#888;\">")
          .append(escapeHtml(tickLabelFormatter.apply(0))).append("</div>");
    }

    private void appendYAxisGrid(StringBuilder sb, double yMax, double interval,
                                  DoubleFunction<String> tickLabelFormatter, Double skipGridlineAt) {
        for (double t = interval; t <= yMax + 0.0001; t += interval) {
            int topPx = clampPx((int) Math.round((1.0 - t / yMax) * CHART_HEIGHT_PX));

            boolean skip = skipGridlineAt != null && Math.abs(t - skipGridlineAt) < 0.01;
            if (!skip) {
                sb.append("<div style=\"position:absolute;z-index:1;left:").append(AXIS_GUTTER_PX)
                  .append("px;right:0;top:").append(topPx).append("px;height:0.5px;background-color:#eee;\"></div>");
            }
            sb.append("<div style=\"position:absolute;z-index:1;left:0;top:").append(Math.max(0, topPx - 4))
              .append("px;width:").append(AXIS_GUTTER_PX - 4)
              .append("px;text-align:right;font-size:7px;color:#888;\">")
              .append(escapeHtml(tickLabelFormatter.apply(t))).append("</div>");
        }
    }

    private void appendXAxisLabels(StringBuilder sb, List<ChecklistDashboardTimeSeriesDTO> series,
                                    int labelStep, boolean isPt) {
        int n = series.size();
        sb.append("<div style=\"padding-left:").append(AXIS_GUTTER_PX).append("px;\">");
        sb.append("<table style=\"width:100%;border-collapse:collapse;table-layout:fixed;\"><tr>");
        for (int i = 0; i < n; i++) {
            // Mesmo texto exibido no frontend — sem cortar/abreviar, só deixa o overflow:hidden
            // do <td> conter o que não couber (evita truncar o W.O na label do modo "Sem agrupamento").
            String label = formatPeriodLabel(series.get(i).getPeriodLabel(), isPt);
            boolean show = (i % labelStep == 0 || i == n - 1);
            sb.append("<td style=\"text-align:center;font-size:7px;white-space:nowrap;color:")
              .append(show ? "#666" : "transparent")
              .append(";overflow:hidden;padding:1px 0;border-bottom:none;background-color:transparent;\">")
              .append(escapeHtml(label)).append("</td>");
        }
        sb.append("</tr></table>");
        sb.append("</div>");
    }

    /** Mesma lógica do formatPeriodLabel() do frontend (checklist-dashboard.ts). */
    private String formatPeriodLabel(String label, boolean isPt) {
        if (label != null && label.matches("\\d{4}-\\d{2}-\\d{2}")) {
            String[] parts = label.split("-");
            String year = parts[0], month = parts[1], day = parts[2];
            return isPt ? (day + "/" + month + "/" + year) : (month + "/" + day + "/" + year);
        }
        if (label != null && label.matches("\\d{4}-\\d{2}")) {
            String[] parts = label.split("-");
            return parts[1] + "/" + parts[0];
        }
        return label;
    }

    /**
     * Ícone de legenda + rótulo. squareSwatch=true renderiza um quadrado (séries de barra);
     * false renderiza uma barra fina horizontal (linha de duração padrão) — evita <svg> dentro
     * de inline-block, que no OpenHTMLtoPDF quebra o ícone para a linha de cima do texto.
     */
    private void appendLegendSwatch(StringBuilder sb, String color, String label, int swatchHeight, boolean squareSwatch) {
        sb.append("<span style=\"display:inline-block;margin:0 6px;vertical-align:middle;\">")
          .append("<span style=\"display:inline-block;width:12px;height:").append(swatchHeight)
          .append("px;background-color:").append(color)
          .append(squareSwatch ? ";border-radius:3px 3px 0 0;" : ";border-radius:1px;")
          .append("vertical-align:middle;\"></span>")
          .append("<span style=\"font-size:8px;vertical-align:middle;margin-left:3px;\">")
          .append(escapeHtml(label)).append("</span></span>");
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private String buildFilterDescription(ChecklistDashboardFilterParams p, boolean isPt) {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmt = isPt ? DATE_FMT_PT : DATE_FMT_EN;
        if (p.startDate() != null || p.endDate() != null) {
            sb.append(isPt ? "Período: " : "Period: ");
            if (p.startDate() != null) sb.append(p.startDate().format(fmt));
            if (p.startDate() != null && p.endDate() != null) sb.append(" – ");
            if (p.endDate() != null) sb.append(p.endDate().format(fmt));
        }
        if (p.smtLines() != null && !p.smtLines().isEmpty()) {
            if (!sb.isEmpty()) sb.append(" | ");
            sb.append(isPt ? "Linhas SMT: " : "SMT Lines: ").append(String.join(", ", p.smtLines()));
        }
        if (p.partNumbers() != null && !p.partNumbers().isEmpty()) {
            if (!sb.isEmpty()) sb.append(" | ");
            sb.append("Part Numbers: ").append(String.join(", ", p.partNumbers()));
        }
        return sb.isEmpty() ? (isPt ? "Sem filtros aplicados" : "No filters applied") : sb.toString();
    }

    private String buildPeriodLabel(ChecklistDashboardFilterParams p, boolean isPt) {
        if (p.startDate() == null && p.endDate() == null) return isPt ? "Todo o período" : "All time";
        DateTimeFormatter fmt = isPt ? DATE_FMT_PT : DATE_FMT_EN;
        String from = p.startDate() != null ? p.startDate().format(fmt) : "—";
        String to = p.endDate() != null ? p.endDate().format(fmt) : "—";
        return from + " – " + to;
    }

    private String formatMinutes(long minutes) {
        if (minutes <= 0) return "0min";
        long h = minutes / 60;
        long m = minutes % 60;
        if (h > 0 && m > 0) return h + "h " + String.format("%02d", m) + "min";
        return h > 0 ? h + "h" : m + "min";
    }
}
