package com.foxconn.smtchangeover.controller.interfaces;

import com.foxconn.smtchangeover.config.SwaggerConfig;
import com.foxconn.smtchangeover.dto.WahaHealthDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = SwaggerConfig.TAG_WAHA_HEALTH)
@RequestMapping("/api/waha-health")
public interface IWahaHealthController {

    @GetMapping("/status")
    @Operation(summary = "Retorna o estado atual de saúde do canal WAHA",
               description = "Indica se o canal está indisponível, quantas falhas consecutivas foram detectadas e desde quando está down.")
    ResponseEntity<WahaHealthDTO.Status> getHealthStatus();
}
