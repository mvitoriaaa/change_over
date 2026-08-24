package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.ITrItemController;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.trItem.TrItemDeliveryRequest;
import com.foxconn.smtchangeover.dto.trItem.TrItemRequest;
import com.foxconn.smtchangeover.dto.trItem.TrItemResponse;
import com.foxconn.smtchangeover.service.TrItemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
@RequestMapping("/api/tr-item")
@RequiredArgsConstructor
@Slf4j
public class TrItemController implements ITrItemController {
    private final TrItemService trItemService;

    @PostMapping
    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE')")
    public ResponseEntity<TrItemResponse> createTrItem(@Valid @RequestBody TrItemRequest trItemRequest) {
        TrItemResponse trItemResponse = trItemService.createTrItem(trItemRequest);
        return new ResponseEntity<>(trItemResponse, HttpStatus.CREATED);
    }

    @GetMapping("current-view-tab")
    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE')")
    public ResponseEntity<Page<TrItemResponse>> getAllTrItemsToCurrentViewTab(
            @RequestParam MultiValueMap<String, String> filters,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable
    ) {
        Page<TrItemResponse> trItemResponsePage = trItemService.getAllTrItemsToCurrentViewTab(filters, startDate, endDate, pageable);
        return new ResponseEntity<>(trItemResponsePage, HttpStatus.OK);
    }

    @GetMapping("history-view-tab")
    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE')")
    public ResponseEntity<Page<TrItemResponse>> getAllTrItemsToHistoryViewTab(
            @RequestParam MultiValueMap<String, String> filters,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable
    ) {
        Page<TrItemResponse> trItemResponsePage = trItemService.getAllTrItemsToHistoryViewTab(filters, startDate, endDate, pageable);
        return new ResponseEntity<>(trItemResponsePage, HttpStatus.OK);
    }

    @PutMapping("update-percentage-separation/{id}")
    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE')")
    public ResponseEntity<TrItemResponse> startTrItemSeparation(@PathVariable("id") Long id) {
        TrItemResponse trItemResponse = trItemService.startTrItemSeparation(id);
        return new ResponseEntity<>(trItemResponse, HttpStatus.OK);
    }

    @PutMapping("delivery")
    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE')")
    public ResponseEntity<TrItemResponse> delivery(@Valid @RequestBody TrItemDeliveryRequest trItemDeliveryRequest) {
        TrItemResponse trItemResponse = trItemService.delivery(trItemDeliveryRequest);
        return new ResponseEntity<>(trItemResponse, HttpStatus.OK);
    }

    @GetMapping("get-part-numbers")
    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE')")
    public ResponseEntity<List<PartNumberDTO>> getAllPartNumbers() {
        List<PartNumberDTO> partNumbers = trItemService.getAvailablePartNumbers();
        return new ResponseEntity<>(partNumbers, HttpStatus.OK);
    }

    @GetMapping("get-smt-lines")
    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE')")
    public ResponseEntity<List<SmtLineDTO>> getAllSmtLines() {
        List<SmtLineDTO> partNumbers = trItemService.getAvailableSmtLines();
        return new ResponseEntity<>(partNumbers, HttpStatus.OK);
    }

    @GetMapping("history/{WorkOderSapNumber}")
    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_WAREHOUSE', 'TECHNICIAN_WAREHOUSE', 'COORDINATOR_WAREHOUSE', 'MANAGER_WAREHOUSE')")
    public ResponseEntity<Page<HistoryDTO>> getTrItemHistoryById(@PathVariable("WorkOderSapNumber") String WorkOderSapNumber, @PageableDefault Pageable pageable) {
        log.info("Getting history for TrItem with Work Order SAP Number: {}", WorkOderSapNumber);

        Page<HistoryDTO> trItemHistory = trItemService.getTrItemHistory(WorkOderSapNumber, pageable);

        return new ResponseEntity<>(trItemHistory, HttpStatus.OK);
    }
}
