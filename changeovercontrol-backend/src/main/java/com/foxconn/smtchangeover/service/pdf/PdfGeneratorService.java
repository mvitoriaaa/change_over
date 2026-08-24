package com.foxconn.smtchangeover.service.pdf;

import com.foxconn.smtchangeover.records.PdfReportConfig;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Serviço genérico de geração de PDF via Thymeleaf + OpenHTMLtoPDF.
 *
 * Responsabilidade única: renderizar um template Thymeleaf como HTML
 * e converter o resultado para PDF (byte[]).
 *
 * Uso para novos relatórios:
 *   1. Crie o template em templates/reports/xxx-report.html
 *   2. Monte o Map de variáveis com os dados do relatório
 *   3. Instancie um PdfReportConfig com título/subtítulo/logos
 *   4. Chame generate("reports/xxx-report", config, variables)
 *
 * O template recebe automaticamente:
 *   - ${config}              → PdfReportConfig completo
 *   - ${logoDataUri}         → logo principal como data URI base64
 *   - ${secondaryLogoDataUri} → logo secundária (ausente se secondaryLogoClasspath for null)
 *   - todas as entradas do Map de variables
 */
@Service
@RequiredArgsConstructor
public class PdfGeneratorService {

    private final TemplateEngine templateEngine;
    private final PdfAssetService pdfAssetService;

    /**
     * Renderiza um template Thymeleaf e converte para PDF.
     *
     * @param templateName nome do template relativo a templates/ (ex: "reports/checklist-report")
     * @param config       configuração de cabeçalho, rodapé e logos
     * @param variables    dados específicos do relatório injetados no template
     * @return bytes do PDF gerado
     */
    public byte[] generate(String templateName, PdfReportConfig config,
                           Map<String, Object> variables) throws IOException {

        Context ctx = new Context();
        ctx.setVariables(variables);
        ctx.setVariable("config", config);
        ctx.setVariable("logoDataUri",
                pdfAssetService.loadImageAsDataUri(config.logoClasspath()));

        if (config.secondaryLogoClasspath() != null) {
            ctx.setVariable("secondaryLogoDataUri",
                    pdfAssetService.loadImageAsDataUri(config.secondaryLogoClasspath()));
        }

        String html = templateEngine.process(templateName, ctx);

        // OpenHTMLtoPDF requires valid XHTML (XML). Thymeleaf outputs HTML5,
        // which may contain bare & characters, unclosed tags, etc. Jsoup serializes
        // the parsed tree back as XML so the input is always well-formed.
        Document jsoupDoc = Jsoup.parse(html);
        jsoupDoc.outputSettings()
                .syntax(Document.OutputSettings.Syntax.xml)
                .charset(StandardCharsets.UTF_8);
        String xhtml = jsoupDoc.html();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.useFastMode();
        builder.useSVGDrawer(new BatikSVGDrawer());
        registerGeneralSansFonts(builder);
        builder.withHtmlContent(xhtml, null);
        builder.toStream(out);
        builder.run();

        return out.toByteArray();
    }

    private void registerGeneralSansFonts(PdfRendererBuilder builder) {
        registerFont(builder, "/fonts/GeneralSans-Regular.ttf",   "GeneralSans", 400, PdfRendererBuilder.FontStyle.NORMAL);
        registerFont(builder, "/fonts/GeneralSans-Italic.ttf",    "GeneralSans", 400, PdfRendererBuilder.FontStyle.ITALIC);
        registerFont(builder, "/fonts/GeneralSans-Medium.ttf",    "GeneralSans", 500, PdfRendererBuilder.FontStyle.NORMAL);
        registerFont(builder, "/fonts/GeneralSans-Semibold.ttf",  "GeneralSans", 600, PdfRendererBuilder.FontStyle.NORMAL);
        registerFont(builder, "/fonts/GeneralSans-Semibold.ttf",  "GeneralSans", 700, PdfRendererBuilder.FontStyle.NORMAL);
    }

    private void registerFont(PdfRendererBuilder builder, String classpathPath,
                               String family, int weight, PdfRendererBuilder.FontStyle style) {
        builder.useFont(
                () -> {
                    InputStream is = getClass().getResourceAsStream(classpathPath);
                    if (is == null) throw new IllegalStateException("Font not found: " + classpathPath);
                    return is;
                },
                family, weight, style, true
        );
    }
}
