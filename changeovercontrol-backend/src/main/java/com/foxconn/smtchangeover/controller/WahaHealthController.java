package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IWahaHealthController;
import com.foxconn.smtchangeover.dto.WahaHealthDTO;
import com.foxconn.smtchangeover.service.WahaHealthMonitorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WahaHealthController implements IWahaHealthController {

    private final WahaHealthMonitorService healthMonitorService;

    @Override
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<WahaHealthDTO.Status> getHealthStatus() {
        WahaHealthDTO.Status status = WahaHealthDTO.Status.builder()
                .down(healthMonitorService.isDown())
                .consecutiveFailures(healthMonitorService.getConsecutiveFailures())
                .failuresThreshold(healthMonitorService.getFailuresThreshold())
                .downSince(healthMonitorService.getDownSince())
                .healthCheckEnabled(healthMonitorService.isEnabled())
                .build();
        return ResponseEntity.ok(status);
    }
}
