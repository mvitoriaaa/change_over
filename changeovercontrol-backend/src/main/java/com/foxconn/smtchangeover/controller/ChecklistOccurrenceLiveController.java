package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IChecklistOccurrenceLiveController;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveFilterOptionsDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveSectionDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrenceLive.ChecklistOccurrenceLiveSummaryDTO;
import com.foxconn.smtchangeover.records.ChecklistOccurrenceLiveFilterParams;
import com.foxconn.smtchangeover.service.ChecklistOccurrenceLiveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/checklist-occurrence/live")
@RequiredArgsConstructor
@Slf4j
public class ChecklistOccurrenceLiveController implements IChecklistOccurrenceLiveController {

    private static final String LIVE_MONITOR_ROLES =
            "hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', " +
            "'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')";

    private final ChecklistOccurrenceLiveService liveService;

    @PreAuthorize(LIVE_MONITOR_ROLES)
    @GetMapping("/summary")
    public ResponseEntity<ChecklistOccurrenceLiveSummaryDTO> getSummary(
            @RequestParam(required = false) List<String> woSapNumbers,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @RequestParam(required = false) Boolean technique) {

        var params = new ChecklistOccurrenceLiveFilterParams(woSapNumbers, smtLines, partNumbers, technique);
        return ResponseEntity.ok(liveService.getSummary(params));
    }

    @PreAuthorize(LIVE_MONITOR_ROLES)
    @GetMapping("/sections")
    public ResponseEntity<List<ChecklistOccurrenceLiveSectionDTO>> getSections(
            @RequestParam(required = false) List<String> woSapNumbers,
            @RequestParam(required = false) List<String> smtLines,
            @RequestParam(required = false) List<String> partNumbers,
            @RequestParam(required = false) Boolean technique,
            @RequestParam(defaultValue = "DEPARTMENT") String groupBy) {

        var params = new ChecklistOccurrenceLiveFilterParams(woSapNumbers, smtLines, partNumbers, technique);
        return ResponseEntity.ok(liveService.getSections(params, groupBy));
    }

    @PreAuthorize(LIVE_MONITOR_ROLES)
    @GetMapping("/filter-options")
    public ResponseEntity<ChecklistOccurrenceLiveFilterOptionsDTO> getFilterOptions() {
        return ResponseEntity.ok(liveService.getFilterOptions());
    }
}
