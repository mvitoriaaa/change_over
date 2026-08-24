package com.foxconn.smtchangeover.records;

/**
 * Configuração de layout para relatórios PDF.
 * Controla cabeçalho, rodapé, logos e orientação.
 * Cada relatório instancia sua própria config via factory method ou construtor.
 *
 * Uso para novo relatório:
 *   PdfReportConfig config = new PdfReportConfig(
 *       "Título", "Subtítulo", "Rodapé Esq", "Rodapé Dir",
 *       "static/images/logo.png", null, true, "portrait"
 *   );
 */
public record PdfReportConfig(
        String headerTitle,
        String headerSubtitle,
        String footerLeftText,
        String footerRightText,
        String logoClasspath,
        String secondaryLogoClasspath,
        boolean showPageNumbers,
        String orientation
) {
    private static String copyright() {
        return "©CHANGE OVER CONTROL ©" + java.time.Year.now().getValue()
                + " Hon Hai Precision Industry Co. All rights reserved";
    }

    public static PdfReportConfig checklistDefault() {
        return new PdfReportConfig(
                "Relatório de Change Over",
                "Execução de Checklist",
                copyright(),
                "",
                "static/images/changeover_logo.png",
                "static/images/foxconn_logo.png",
                true,
                "portrait"
        );
    }

    public static PdfReportConfig checklistV2Default() {
        return new PdfReportConfig(
                "Relatório Final de Change Over",
                "Execução de Checklist",
                copyright(),
                "",
                "static/images/changeover_logo.png",
                "static/images/foxconn_logo.png",
                true,
                "portrait"
        );
    }

    public static PdfReportConfig checklistV2DefaultEn() {
        return new PdfReportConfig(
                "Change Over Final Report",
                "Checklist Execution",
                copyright(),
                "",
                "static/images/changeover_logo.png",
                "static/images/foxconn_logo.png",
                true,
                "portrait"
        );
    }

    public static PdfReportConfig checklistDashboardDefault() {
        return new PdfReportConfig(
                "Relatório de Execuções de Checklist",
                "Dashboard Operacional",
                copyright(),
                "",
                "static/images/changeover_logo.png",
                "static/images/foxconn_logo.png",
                true,
                "portrait"
        );
    }

    public static PdfReportConfig checklistDashboardDefaultEn() {
        return new PdfReportConfig(
                "Checklist Execution Report",
                "Operational Dashboard",
                copyright(),
                "",
                "static/images/changeover_logo.png",
                "static/images/foxconn_logo.png",
                true,
                "portrait"
        );
    }

    public static PdfReportConfig checklistDefaultEn() {
        return new PdfReportConfig(
                "Change Over Report",
                "Checklist Execution",
                copyright(),
                "",
                "static/images/changeover_logo.png",
                "static/images/foxconn_logo.png",
                true,
                "portrait"
        );
    }
}
