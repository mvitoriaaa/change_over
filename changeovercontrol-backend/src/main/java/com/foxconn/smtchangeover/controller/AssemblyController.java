
package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IAssemblyController;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.assembly.*;
import com.foxconn.smtchangeover.dto.assemblyView.AssemblyViewResponseDTO;
import com.foxconn.smtchangeover.service.AssemblyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/assembly")
@RequiredArgsConstructor
@Slf4j
public class AssemblyController implements IAssemblyController {

    private final AssemblyService assemblyService;

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @GetMapping
    public ResponseEntity<Page<AssemblyViewResponseDTO>> getByFilters(
            @RequestParam MultiValueMap<String, String> filters,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable
    ) {
        String tab = filters.getFirst("tab");
        if ("historico".equalsIgnoreCase(tab)) {
            return getHistory(filters, startDate, endDate, pageable);
        }
        return getActive(filters, pageable);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @GetMapping("/active")
    public ResponseEntity<Page<AssemblyViewResponseDTO>> getActive(
            @RequestParam MultiValueMap<String, String> filters,
            Pageable pageable) {
        return ResponseEntity.ok(assemblyService.getActiveAssemblies(filters, pageable));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @GetMapping("/history-list")
    public ResponseEntity<Page<AssemblyViewResponseDTO>> getHistory(
            @RequestParam MultiValueMap<String, String> filters,
            @RequestParam(value = "startDate", required = false) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) LocalDateTime endDate,
            Pageable pageable) {
        return ResponseEntity.ok(assemblyService.getHistoryAssemblies(filters, startDate, endDate, pageable));
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @PostMapping("start")
    public ResponseEntity<Void> startAssembly(
            @Valid @RequestBody AssemblyStartRequestDTO requestDTO
    ) {
        assemblyService.startAssembly(requestDTO);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @PostMapping("pause")
    public ResponseEntity<Void> pauseAssembly(
            @Valid
            @RequestBody
            AssemblyPauseRquestDTO assemblyPaused
    ) {
        assemblyService.pauseAssembly(assemblyPaused);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @PatchMapping("resume/{id}")
    public ResponseEntity<Void> resumeAssembly(@PathVariable("id") Long id) {
        assemblyService.resumeAssembly(id);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @PostMapping("finish")
    public ResponseEntity<AssemblyResponseDTO> finishAssembly(
            @Valid @RequestBody AssemblyFinishRequestDTO requestDTO
    ) {
        AssemblyResponseDTO response = assemblyService.finishAssembly(requestDTO);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @PostMapping("{assemblyId}/reset")
    public ResponseEntity<AssemblyResponseDTO> resetAssembly(
            @PathVariable("assemblyId") Long assemblyId,
            @RequestParam("managerUsername") String managerUsername
    ) {
        AssemblyResponseDTO response = assemblyService.resetAssembly(assemblyId, managerUsername);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @PutMapping("material-percentage")
    public ResponseEntity<AssemblyResponseDTO> updateMaterialReceivedPercentage(
            @RequestParam("workOrderId") Long workOrderId,
            @RequestParam("percentage") Integer percentage
    ) {
        AssemblyResponseDTO response = assemblyService.updateMaterialReceivedPercentage(workOrderId, percentage);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @GetMapping("work-order/{workOrderId}")
    public ResponseEntity<AssemblyResponseDTO> getAssemblyByWorkOrderId(
            @PathVariable("workOrderId") Long workOrderId
    ) {
        Optional<AssemblyResponseDTO> response = assemblyService.getAssemblyByWorkOrderId(workOrderId);
        return response
                .map(assembly -> new ResponseEntity<>(assembly, HttpStatus.OK))
                .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @GetMapping("part-numbers")
    public ResponseEntity<List<AssemblyPartNumberDTO>> getAllPartNumbers() {
        List<AssemblyPartNumberDTO> partNumbers = assemblyService.getAvailablePartNumbers();
        return new ResponseEntity<>(partNumbers, HttpStatus.OK);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @GetMapping("smt-lines")
    public ResponseEntity<List<AssemblySmtLineDTO>> getAllSmtLines() {
        List<AssemblySmtLineDTO> smtLines = assemblyService.getAvailableSmtLines();
        return new ResponseEntity<>(smtLines, HttpStatus.OK);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_KITTING_ASSEMBLY', 'TECHNICIAN_KITTING_ASSEMBLY', 'COORDINATOR_KITTING_ASSEMBLY', 'MANAGER_KITTING_ASSEMBLY')")
    @GetMapping("/assembly-history/{workOrderId}")
    public ResponseEntity<Page<HistoryDTO>> getAssemblyHistoryEvents(
            @PathVariable("workOrderId") Long workOrderId,
            @PageableDefault Pageable pageable
    ) {
        Page<HistoryDTO> history = assemblyService.getAssemblyHistoryEvents(workOrderId, pageable);
        return ResponseEntity.ok(history);
    }
}
