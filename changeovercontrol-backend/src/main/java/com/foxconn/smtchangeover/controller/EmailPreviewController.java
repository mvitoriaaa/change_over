package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.dto.MailLangContentDTO;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/dev")
@Profile("dev") // Secures this so it NEVER runs in production
public class EmailPreviewController {

    @GetMapping("/preview-email")
    public String previewEmail(Model model) {
        MailLangContentDTO pt = new MailLangContentDTO(
                "Aviso de Mudança (Preview)",
                "<p>Olá, <strong>João Silva</strong>!</p><p>Este é um teste de layout do corpo do email.</p>",
                "http://localhost:3000"
        );

        MailLangContentDTO en = new MailLangContentDTO(
                "Changeover Notice (Preview)",
                "<p>Hello, <strong>John Doe</strong>!</p><p>This is a layout test for the email body.</p>",
                "http://localhost:3000"
        );

        // Add to model so Thymeleaf can read them
        model.addAttribute("pt", pt);
        model.addAttribute("en", en); // Set to null if you want to test the 1-column layout

        // Return the name of your HTML file (without the .html extension)
        return "changeover-email";
    }
}