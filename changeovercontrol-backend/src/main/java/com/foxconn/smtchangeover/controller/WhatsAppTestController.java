package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.service.WhatsAppNotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = SwaggerConfig.TAG_WHATSAPP)
@RestController
@RequestMapping("/api/whatsapp/test")
@RequiredArgsConstructor
public class WhatsAppTestController {

    private final WhatsAppNotificationService whatsAppNotificationService;

    @Operation(summary = "Envia mensagem de teste via WhatsApp (WAHA)",
               description = "Endpoint temporário para validar a integração com o WAHA. Informe o chatId e o texto da mensagem.")
    @PostMapping("/send")
    public ResponseEntity<String> sendTestMessage(
            @RequestParam String chatId,
            @RequestParam String text) {
        whatsAppNotificationService.sendMessage(chatId, text);
        return ResponseEntity.ok("Mensagem enviada para " + chatId);
    }
}
