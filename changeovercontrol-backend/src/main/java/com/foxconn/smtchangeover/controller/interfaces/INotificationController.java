package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.NotificationDTO;
import com.foxconn.smtchangeover.dto.NotificationRecipientDTO;
import com.foxconn.smtchangeover.dto.NotificationTypeDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Tag(name = SwaggerConfig.TAG_NOTIFICATIONS)
public interface INotificationController {

    // --- Notification Types ---
    @Operation(summary = "Listar todos os tipos de notificação")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"))
    @GetMapping("/types")
    ResponseEntity<List<NotificationTypeDTO.Response>> getAllTypes();

    // --- Notifications ---
    @Operation(summary = "Listar notificações paginadas")
    @GetMapping
    ResponseEntity<Page<NotificationDTO.Response>> getAllNotifications(@ParameterObject Pageable pageable);

    @Operation(summary = "Buscar notificação por ID com destinatários")
    @GetMapping("/{id}")
    ResponseEntity<NotificationDTO.ResponseWithRecipients> getNotificationById(
            @Parameter(description = "ID da notificação", required = true) @PathVariable Long id);

    // --- Recipients ---

    @Operation(
            summary = "Listar destinatários com reenvio pendente",
            description = "Retorna todos os destinatários com status SENT cujo nextRetryAt já passou, ou seja, que serão processados no próximo ciclo do scheduler."
    )
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Lista retornada com sucesso",
            content = @Content(schema = @Schema(implementation = NotificationRecipientDTO.Response.class))))
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    @GetMapping("/recipients/pending-retries")
    ResponseEntity<List<NotificationRecipientDTO.Response>> getPendingRetries();

    @Operation(
            summary = "Cancelar reenvio de um destinatário",
            description = "Define o status do destinatário como CANCELLED e zera o nextRetryAt, impedindo futuros reenvios pelo scheduler."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Reenvio cancelado com sucesso"),
            @ApiResponse(responseCode = "404", description = "Destinatário não encontrado")
    })
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    @DeleteMapping("/recipients/{recipientId}/cancel")
    ResponseEntity<Void> cancelRecipientRetry(
            @Parameter(description = "ID do destinatário", required = true) @PathVariable Long recipientId);

    // --- Action Link ---

    @Operation(
            summary = "Validar link de ação",
            description = """
                    Endpoint público. Valida o token do link de ação recebido por email/WhatsApp.
                    
                    - Token válido: marca como usado, atualiza status do destinatário para ACKNOWLEDGED
                      e redireciona para a URL de ação da notificação.
                    - Token inválido/expirado/já utilizado: redireciona para `{frontend-url}/invalid-link`.
                    """
    )
    @ApiResponses(@ApiResponse(responseCode = "302", description = "Redirecionamento"))
    @GetMapping("/action/{token}")
    ResponseEntity<Void> validateActionLink(
            @Parameter(description = "Token do link de ação", required = true) @PathVariable String token);
}