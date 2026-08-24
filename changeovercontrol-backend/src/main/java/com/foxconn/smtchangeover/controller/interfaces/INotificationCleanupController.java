package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.NotificationCleanupLogDTO;
import com.foxconn.smtchangeover.dto.PageDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;

@Tag(name = SwaggerConfig.TAG_NOTIFICATION_CLEANUP)
public interface INotificationCleanupController {

    @Operation(
            summary = "Listar execuções da rotina de limpeza de notificações",
            description = "Retorna lista paginada das execuções da rotina de retenção de notificações, " +
                    "da mais recente para a mais antiga, com quantidade removida e status. " +
                    "Acesso restrito ao super admin."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de execuções recuperada com sucesso",
                    content = @Content(schema = @Schema(implementation = NotificationCleanupLogDTO.Response.class))),
            @ApiResponse(responseCode = "403", description = "Usuário sem permissão (apenas ADMIN)")
    })
    @GetMapping("/logs")
    ResponseEntity<PageDTO<NotificationCleanupLogDTO.Response>> getLogs(@ParameterObject Pageable pageable);
}
