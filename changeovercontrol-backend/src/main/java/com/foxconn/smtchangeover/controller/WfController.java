package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IWfController;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.wf.WfRequestDTO;
import com.foxconn.smtchangeover.dto.wf.WfResponseDTO;
import com.foxconn.smtchangeover.dto.wfView.WfViewResponseDTO;
import com.foxconn.smtchangeover.history.WfHistoryService;
import com.foxconn.smtchangeover.model.Wf;
import com.foxconn.smtchangeover.service.WfService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;


@RestController
@RequestMapping("/api/wf")
public class WfController implements IWfController {

    private final WfService wfService;
    private final WfHistoryService wfHistoryService;

    public WfController(WfService wfService, WfHistoryService wfHistoryService) {
        this.wfService = wfService;
        this.wfHistoryService = wfHistoryService;
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_WF', 'TECHNICIAN_KITTING_WF', 'COORDINATOR_KITTING_WF', 'MANAGER_KITTING_WF')")
    @GetMapping
    public ResponseEntity<Page<WfViewResponseDTO>> getAllWfs(
            @RequestParam MultiValueMap<String, String> filters,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable
    ) {
        if (keyword != null && !keyword.isEmpty()) {
            filters.set("keyword", keyword);
        }

        return new ResponseEntity<>(wfService.getAllWfForCurrentViewTab(filters, startDate, endDate, pageable), HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_WF', 'TECHNICIAN_KITTING_WF', 'COORDINATOR_KITTING_WF', 'MANAGER_KITTING_WF')")
    @GetMapping("/get-part-numbers")
    public ResponseEntity<List<PartNumberDTO>> getAllPartNumbers() {
        List<PartNumberDTO> partNumbers = wfService.getAvailablePartNumbers();
        return new ResponseEntity<>(partNumbers, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_WF', 'TECHNICIAN_KITTING_WF', 'COORDINATOR_KITTING_WF', 'MANAGER_KITTING_WF')")
    @GetMapping("history/{partNumber}")
    public ResponseEntity<Page<HistoryDTO>> getWfHistoryById(
            @PathVariable("partNumber") String partNumber,
            @RequestParam(value = "woSapNumber", required = false) String woSapNumber,
            @PageableDefault Pageable pageable) {

        Page<HistoryDTO> wfHistory = wfHistoryService.getWFHistory(partNumber, woSapNumber, pageable);
        return new ResponseEntity<>(wfHistory, HttpStatus.OK);
    }


    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_WF', 'TECHNICIAN_KITTING_WF', 'COORDINATOR_KITTING_WF', 'MANAGER_KITTING_WF')")
    @PostMapping
    public ResponseEntity<WfResponseDTO> createWf(@Valid @RequestBody WfRequestDTO wfRequestDTO) {
        Wf createWf = wfService.createWf(wfRequestDTO);
        WfResponseDTO wfResponseDTO = WfResponseDTO.fromEntity(createWf);
        return new ResponseEntity<>(wfResponseDTO, HttpStatus.CREATED);
    }
}
