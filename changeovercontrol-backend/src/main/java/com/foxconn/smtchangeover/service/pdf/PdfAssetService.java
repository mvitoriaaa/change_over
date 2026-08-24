package com.foxconn.smtchangeover.service.pdf;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Base64;

/**
 * Utilitário para embutir recursos visuais em templates PDF via data URI base64.
 */
@Service
public class PdfAssetService {

    /**
     * Converte uma imagem do classpath em data URI base64 pronta para uso em &lt;img src="..."&gt;.
     */
    public String loadImageAsDataUri(String classpathPath) throws IOException {
        ClassPathResource resource = new ClassPathResource(classpathPath);
        byte[] bytes = resource.getInputStream().readAllBytes();
        String base64 = Base64.getEncoder().encodeToString(bytes);
        return "data:" + detectMediaType(classpathPath) + ";base64," + base64;
    }

    /**
     * Gera um gauge SVG idêntico ao do frontend (ECharts semicírculo tricolor).
     *
     * <p>Semicírculo de 180° (esquerda) a 0° (direita) passando pelo topo.
     * Zonas: verde 0–4 h, amarelo 4–6 h, vermelho 6–8 h.
     * A agulha aponta para min(totalTimeMinutes, 480) minutos.
     * O texto central exibe o tempo decorrido ou o atraso (se > 240 min).
     */
    public String generateGaugeSvg(long totalTimeMinutes) {
        final int cx = 200, cy = 188;
        final int rOuter = 135, rInner = 80;
        final int labelR  = rOuter + 12;   // fora do arco (rOuter + margem)
        final int needleLen = 125;
        final String cGreen  = "#43A047";
        final String cYellow = "#F9A825";
        final String cRed    = "#E53935";
        final String cNeedle = "#002B5C";
        final long standardMinutes = 240L;

        double valueHours = Math.min(totalTimeMinutes / 60.0, 8.0);
        double needleDeg  = 180.0 - (valueHours / 8.0) * 180.0;
        double needleRad  = Math.toRadians(needleDeg);
        double needleX    = cx + needleLen * Math.cos(needleRad);
        double needleY    = cy - needleLen * Math.sin(needleRad);

        String centerText;
        String centerColor;
        if (totalTimeMinutes > standardMinutes) {
            long delay = totalTimeMinutes - standardMinutes;
            centerText  = "-" + (delay / 60) + "h " + (delay % 60) + "min";
            centerColor = cRed;
        } else {
            centerText  = (totalTimeMinutes / 60) + "h " + (totalTimeMinutes % 60) + "min";
            centerColor = "#1a3a5c";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 262\"")
          .append(" width=\"370\" height=\"242\" style=\"display:block;margin:0 auto;\">");

        appendArcPath(sb, cx, cy, rOuter, rInner, 180, 90, cGreen);
        appendArcPath(sb, cx, cy, rOuter, rInner, 90,  45, cYellow);
        appendArcPath(sb, cx, cy, rOuter, rInner, 45,   0, cRed);

        appendGaugeLabel(sb, cx, cy, labelR,      90, "4h", "middle");
        appendGaugeLabel(sb, cx, cy, labelR + 10, 45, "6h", "middle");
        appendGaugeLabel(sb, cx, cy, labelR,       0, "8h", "start");

        // Ponteiro: trapézio que afina da base (= diâmetro do círculo) até ponta arredondada.
        // O círculo central é desenhado por cima, criando o efeito de base semicircular.
        double ndx   = Math.cos(needleRad);          // direção x (SVG)
        double ndy   = -Math.sin(needleRad);         // direção y (SVG, y cresce para baixo)
        double npx   = Math.sin(needleRad);          // perpendicular x
        double npy   = Math.cos(needleRad);          // perpendicular y
        double baseHW = 7.5;                         // meia-largura na base (= raio do círculo)
        double tipHW  = 1.5;                         // meia-largura na ponta
        double bRx = cx + baseHW * npx, bRy = cy + baseHW * npy;
        double bLx = cx - baseHW * npx, bLy = cy - baseHW * npy;
        double tRx = needleX + tipHW * npx, tRy = needleY + tipHW * npy;
        double tLx = needleX - tipHW * npx, tLy = needleY - tipHW * npy;
        double ctX  = needleX + 4.0 * ndx,  ctY  = needleY + 4.0 * ndy;  // ctrl ponta arredondada

        sb.append(String.format(
            "<path d=\"M %.2f %.2f L %.2f %.2f Q %.2f %.2f %.2f %.2f L %.2f %.2f Z\" fill=\"%s\"/>",
            bRx, bRy, tRx, tRy, ctX, ctY, tLx, tLy, bLx, bLy, cNeedle));

        sb.append(String.format(
            "<circle cx=\"%d\" cy=\"%d\" r=\"8\" fill=\"%s\"/>",
            cx, cy, cNeedle));

        sb.append(String.format(
            "<text x=\"%d\" y=\"%d\" text-anchor=\"middle\"" +
            " font-family=\"Arial,Helvetica,sans-serif\" font-size=\"15\"" +
            " font-weight=\"bold\" fill=\"%s\">%s</text>",
            cx, cy + 38, centerColor, centerText));

        // Legenda de cores — centralizada no viewBox (400px).
        int legY = 244;
        int rs   = 11;  // tamanho do quadrado
        // Verde — x=59
        sb.append(String.format("<rect x=\"59\" y=\"%d\" width=\"%d\" height=\"%d\" rx=\"2\" fill=\"%s\"/>", legY, rs, rs, cGreen));
        sb.append(String.format("<text x=\"75\" y=\"%d\" font-family=\"Arial,Helvetica,sans-serif\" font-size=\"11\" fill=\"#333\">Tempo estimado</text>", legY + 9));
        // Amarelo — x=191
        sb.append(String.format("<rect x=\"191\" y=\"%d\" width=\"%d\" height=\"%d\" rx=\"2\" fill=\"%s\"/>", legY, rs, rs, cYellow));
        sb.append(String.format("<text x=\"207\" y=\"%d\" font-family=\"Arial,Helvetica,sans-serif\" font-size=\"11\" fill=\"#333\">Atrasado</text>", legY + 9));
        // Vermelho — x=284
        sb.append(String.format("<rect x=\"284\" y=\"%d\" width=\"%d\" height=\"%d\" rx=\"2\" fill=\"%s\"/>", legY, rs, rs, cRed));
        sb.append(String.format("<text x=\"300\" y=\"%d\" font-family=\"Arial,Helvetica,sans-serif\" font-size=\"11\" fill=\"#333\">Atraso cr&#237;tico</text>", legY + 9));

        sb.append("</svg>");
        return sb.toString();
    }

    // Segmento de donut de startDeg→endDeg (graus matemáticos, startDeg > endDeg, arco pelo topo).
    // Arco externo: sweep=1 (θ crescente = horário em SVG → sobe pelo topo com centro correto).
    // Arco interno: sweep=0 (θ decrescente = retorna pela mesma região).
    private void appendArcPath(StringBuilder sb, int cx, int cy,
                                int rOuter, int rInner,
                                double startDeg, double endDeg, String color) {
        double sRad = Math.toRadians(startDeg);
        double eRad = Math.toRadians(endDeg);

        double ox1 = cx + rOuter * Math.cos(sRad);
        double oy1 = cy - rOuter * Math.sin(sRad);
        double ox2 = cx + rOuter * Math.cos(eRad);
        double oy2 = cy - rOuter * Math.sin(eRad);
        double ix2 = cx + rInner * Math.cos(eRad);
        double iy2 = cy - rInner * Math.sin(eRad);
        double ix1 = cx + rInner * Math.cos(sRad);
        double iy1 = cy - rInner * Math.sin(sRad);

        int largeArc = (startDeg - endDeg) > 180 ? 1 : 0;

        sb.append(String.format(
            "<path d=\"M %.2f %.2f A %d %d 0 %d 1 %.2f %.2f" +
            " L %.2f %.2f A %d %d 0 %d 0 %.2f %.2f Z\" fill=\"%s\"/>",
            ox1, oy1, rOuter, rOuter, largeArc, ox2, oy2,
            ix2, iy2, rInner, rInner, largeArc, ix1, iy1,
            color));
    }

    private void appendGaugeLabel(StringBuilder sb, int cx, int cy, int radius,
                                   double angleDeg, String text, String anchor) {
        double rad = Math.toRadians(angleDeg);
        double x   = cx + radius * Math.cos(rad);
        double y   = cy - radius * Math.sin(rad) + 5;
        sb.append(String.format(
            "<text x=\"%.2f\" y=\"%.2f\" text-anchor=\"%s\"" +
            " font-family=\"Arial,Helvetica,sans-serif\" font-size=\"16\"" +
            " font-weight=\"bold\" fill=\"#040404\">%s</text>",
            x, y, anchor, text));
    }

    private String detectMediaType(String path) {
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".svg")) return "image/svg+xml";
        return "image/png";
    }
}
