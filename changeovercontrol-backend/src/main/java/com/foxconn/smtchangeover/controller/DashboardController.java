package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IDashboardController;
import com.foxconn.smtchangeover.dto.DashboardDTO;
import com.foxconn.smtchangeover.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class DashboardController implements IDashboardController {

    private final DashboardService dashboardService;

    @Override
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DashboardDTO.ChangeoverData> getChangeoverData(
            String period,
            List<String> smtLines,
            List<String> partNumbers
    ) {
        return ResponseEntity.ok(dashboardService.getChangeoverData(period, smtLines, partNumbers));
    }

    @Override
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DashboardDTO.FilterOptions> getFilterOptions() {
        return ResponseEntity.ok(dashboardService.getFilterOptions());
    }
}
