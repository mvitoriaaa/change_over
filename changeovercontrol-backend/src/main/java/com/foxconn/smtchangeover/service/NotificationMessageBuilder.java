package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.NotificationRecipientMessageDTO;
import com.foxconn.smtchangeover.enums.LanguageRef;
import com.foxconn.smtchangeover.enums.NotificationChannel;

import java.util.ArrayList;
import java.util.List;

final class NotificationMessageBuilder {

    private NotificationMessageBuilder() {
    }

    static List<NotificationRecipientMessageDTO.Request> pushAndBilingualEmail(
            String pushSubjectPt,
            String pushMessagePt,
            String pushSubjectEn,
            String pushMessageEn,
            String emailSubjectPt,
            String emailBodyPt,
            String emailSubjectEn,
            String emailBodyEn
    ) {
        List<NotificationRecipientMessageDTO.Request> messages = new ArrayList<>();
        messages.add(NotificationRecipientMessageDTO.Request.builder()
                .channel(NotificationChannel.PUSH_IN)
                .languageCode(LanguageRef.PT_BR.getCode())
                .subject(pushSubjectPt)
                .message(pushMessagePt)
                .build());
        messages.add(NotificationRecipientMessageDTO.Request.builder()
                .channel(NotificationChannel.PUSH_IN)
                .languageCode(LanguageRef.EN.getCode())
                .subject(pushSubjectEn)
                .message(pushMessageEn)
                .build());
        messages.add(NotificationRecipientMessageDTO.Request.builder()
                .channel(NotificationChannel.EMAIL)
                .languageCode(LanguageRef.PT_BR.getCode())
                .subject(emailSubjectPt)
                .message(emailBodyPt)
                .build());
        messages.add(NotificationRecipientMessageDTO.Request.builder()
                .channel(NotificationChannel.EMAIL)
                .languageCode(LanguageRef.EN.getCode())
                .subject(emailSubjectEn)
                .message(emailBodyEn)
                .build());
        return messages;
    }

    static String simpleBody(String greeting,
                             String recipientName,
                             String intro,
                             List<Field> fields,
                             String buttonUrl,
                             String buttonLabel,
                             LanguageRef lang
    ) {
        StringBuilder html = new StringBuilder();
        html.append("<p style=\"margin: 0 0 12px 0;\">")
                .append(greeting).append(", <strong>").append(escapeHtml(recipientName)).append("</strong>!")
                .append("</p>");
        html.append("<p style=\"margin: 0 0 16px 0;\">")
                .append(escapeHtml(intro))
                .append("</p>");

        if (fields != null) {
            for (Field field : fields) {
                if (field != null && field.value() != null && !field.value().isBlank()) {
                    html.append("<p style=\"margin: 0 0 4px 0;\"><strong>")
                            .append(escapeHtml(field.label()))
                            .append(":</strong> ")
                            .append(escapeHtml(field.value()))
                            .append("</p>");
                }
            }
        }

        appendButton(html, buttonUrl, buttonLabel);
        appendLinkFallback(html, buttonUrl, lang);
        return html.toString();
    }

    static Field field(String label, Object value) {
        return new Field(label, value == null ? null : String.valueOf(value));
    }

    static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private static void appendButton(StringBuilder html, String url, String label) {
        if (url == null || url.isBlank()) return;
        html.append("<div style='text-align: center; margin: 32px 0;'>")
                .append("<a href='").append(escapeHtml(url)).append("' ")
                .append("style='background-color: #0077ff; color: white; padding: 12px 28px; ")
                .append("text-decoration: none; border-radius: 4px; font-size: 16px; display: inline-block;'>")
                .append(escapeHtml(label))
                .append("</a></div>");
    }

    private static void appendLinkFallback(StringBuilder html, String url, LanguageRef lang) {
        if (url == null || url.isBlank()) return;
        switch (lang) {
            case LanguageRef.PT_BR:
                html.append("<p style=\"margin: 0; font-size: 11px; color: #999999;\">Caso o botão não funcione, copie e cole o endereço abaixo no seu navegador:<br/> <span style=\"word-break: break-all;\">")
                    .append(url).append("</span> </p>").append("<p style='color: #888; font-size: 12px;'>Se você não reconhece este e-mail, ignore-o.</p>");
                break;
            case LanguageRef.EN:
                html.append("<p style=\"margin: 0; font-size: 11px; color: #999999;\">If the button does not work, copy and paste the address below into your browser:<br/> <span style=\"word-break: break-all;\">")
                    .append(url).append("</span> </p>").append("<p style='color: #888; font-size: 12px;'>If you do not recognize this email, please ignore it.</p>");
                break;
            default:
                return;
        }
    }

//    public static List<NotificationRecipientMessageDTO.Request> pushAndBilingualEmail(String subjectPt, String message, String format, String s, String format1, String s1) {
//        return null;
//    }

    record Field(String label, String value) { }
}
