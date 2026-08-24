package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.MailLangContentDTO;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

    @Value("${spring.mail.username}")
    private String sender;

    @Value("${app.mail.enabled:true}")
    private boolean mailEnabled;

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    /**
     * Sends a dual-language (or single-language) template email.
     * Pass null to ptContent or enContent to hide that specific column.
     */
    public void sendTemplateEmail(
            String to,
            String emailSubjectLine,
            MailLangContentDTO ptContent,
            MailLangContentDTO enContent,
            Optional<String> extraLog
    ) {
        // 1. Prepare Thymeleaf Context
        Context context = new Context();
        context.setVariable("pt", ptContent);
        context.setVariable("en", enContent);

        // 2. Process HTML template
        String htmlContent = templateEngine.process("changeover-email", context);

        // 3. Define the inline images mapping based on your directory structure
        Map<String, String> inlineImages = Map.of(
                "brazilFlag", "static/images/brazil_flag.png",
                "usaFlag", "static/images/usa_flag.png",
                "foxconnWhiteLogo", "static/images/foxconn_white_name.png",
                "emailLogos", "static/images/email_logos.png"
        );

        // 4. Send the email
        send(to, emailSubjectLine, htmlContent, inlineImages, extraLog);
    }

    /**
     * Core send method that handles the HTML and CID Attachments
     */
    public void send(String to, String subject, String htmlContent, Map<String, String> inlineImages, Optional<String> extraLog) {
        if (!mailEnabled) {
            log.info("[MAIL DISABLED] Skipping send to: {} | subject: {}", to, subject);
            extraLog.ifPresent(eLog -> log.info("[MAIL DISABLED] extra log: {}", eLog));
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(sender);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            // Add inline images
            for (Map.Entry<String, String> entry : inlineImages.entrySet()) {
                String cid = entry.getKey();
                String imagePath = entry.getValue();
                ClassPathResource imageResource = new ClassPathResource(imagePath);

                if (imageResource.exists()) {
                    helper.addInline(cid, imageResource);
                } else {
                    log.warn("Image not found at path: {}", imagePath);
                }
            }

            mailSender.send(message);

            log.info("mail sent to: {}", to);
            extraLog.ifPresent(eLog -> log.info("extra log: {}", eLog));
        } catch (Exception e) {
            log.error("error in mail send to {}: {}", to, e.getMessage());
            throw new RuntimeException("Failed to send email to " + to, e);
        }
    }
}