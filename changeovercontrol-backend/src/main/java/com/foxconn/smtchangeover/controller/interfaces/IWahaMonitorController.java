package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.WahaMonitorDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Tag(name = SwaggerConfig.TAG_WAHA_MONITOR, description = "Monitoramento de envios WhatsApp (WAHA)")
@RequestMapping("/api/waha-monitor")
public interface IWahaMonitorController {

    @Operation(summary = "Estatísticas do dia (contagem de envios, limite, fila)")
    @GetMapping("/stats")
    ResponseEntity<WahaMonitorDTO.Stats> getStats();

    @Operation(summary = "Log de envios paginado (mais recentes primeiro)")
    @GetMapping("/logs")
    ResponseEntity<Page<WahaMonitorDTO.AlertLog>> getLogs(Pageable pageable);

    @Operation(summary = "Entradas pendentes na fila de alertas")
    @GetMapping("/queue")
    ResponseEntity<List<WahaMonitorDTO.AlertQueue>> getPendingQueue();

    @Operation(summary = "Contagem de envios por hora do dia atual (fuso Manaus)")
    @GetMapping("/hourly-stats")
    ResponseEntity<List<WahaMonitorDTO.HourlyStat>> getHourlyStats();

    @Operation(summary = "SSE stream — emite 'waha-update' sempre que há mudança na fila ou nos envios")
    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter streamEvents();
}
