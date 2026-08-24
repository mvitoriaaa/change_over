package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.InAppNotificationDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = SwaggerConfig.TAG_IN_APP_NOTIFICATIONS)
public interface IInAppNotificationController {

    @Operation(summary = "Conta notificações não lidas do usuário autenticado")
    @GetMapping("/count")
    ResponseEntity<Long> countUnread();

    @Operation(summary = "Lista notificações in-app do usuário autenticado (paginado, mais recentes primeiro)")
    @GetMapping
    ResponseEntity<Page<InAppNotificationDTO.Response>> list(
            @Parameter(description = "Número da página (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Tamanho da página") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Filtro de status: ALL, READ, UNREAD") @RequestParam(defaultValue = "ALL") String status,
            @Parameter(description = "Data de início (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data de fim (yyyy-MM-dd)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    );

    @Operation(summary = "Últimas 5 notificações não lidas do usuário autenticado")
    @GetMapping("/recent-unread")
    ResponseEntity<List<InAppNotificationDTO.Response>> recentUnread();

    @Operation(summary = "Marca uma notificação como lida")
    @PatchMapping("/{id}/read")
    ResponseEntity<Void> markAsRead(@PathVariable Long id);

    @Operation(summary = "Marca uma notificação como não lida")
    @PatchMapping("/{id}/unread")
    ResponseEntity<Void> markAsUnread(@PathVariable Long id);

    @Operation(summary = "Marca todas as notificações como lidas")
    @PatchMapping("/read-all")
    ResponseEntity<Void> markAllAsRead();
}
