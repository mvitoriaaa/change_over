package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.VoidDTO;
import com.foxconn.smtchangeover.controller.interfaces.IWorkOrderController;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.SmtLineDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderPriorityRequestDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderRequestDTO;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderResponseDTO;
import com.foxconn.smtchangeover.history.WorkOrderHistoryService;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.service.WorkOrderService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderController implements IWorkOrderController {
    @Autowired
    private WorkOrderService workOrderService;
    @Autowired
    private WorkOrderHistoryService workOrderHistoryService;

    // POR FAVOR NÃO USE ESTE ENDPOINT ELE É EXCLUSIVO PARA O INTEGRAÇÃO!!!!!!!
    @PostMapping("/integration")
    public ResponseEntity<WorkOrderResponseDTO> createWorkOrderByIntegration(@Valid @RequestBody WorkOrderRequestDTO workOrder) {
        WorkOrder createdWorkOrder = workOrderService.createWorkOrder(workOrder, true);
        WorkOrderResponseDTO workOrderResponseDTO = WorkOrderResponseDTO.fromEntity(createdWorkOrder);
        return new ResponseEntity<>(workOrderResponseDTO, HttpStatus.CREATED);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PLANNING_PRIORITIZATION', 'TECHNICIAN_PLANNING_PRIORITIZATION', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION')")
    @PostMapping
    public ResponseEntity<WorkOrderResponseDTO> createWorkOrder(@Valid @RequestBody WorkOrderRequestDTO workOrder) {
        WorkOrder createdWorkOrder = workOrderService.createWorkOrder(workOrder, false);
        WorkOrderResponseDTO workOrderResponseDTO = WorkOrderResponseDTO.fromEntity(createdWorkOrder);
        return new ResponseEntity<>(workOrderResponseDTO, HttpStatus.CREATED);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PLANNING_PRIORITIZATION', 'TECHNICIAN_PLANNING_PRIORITIZATION', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION')")
    @GetMapping("/{id}")
    public ResponseEntity<WorkOrderResponseDTO> getWorkOrderById(@PathVariable("id") Long id) {
        WorkOrder workOrder = workOrderService.getWorkOrderById(id);
        WorkOrderResponseDTO workOrderResponseDTO = WorkOrderResponseDTO.fromEntity(workOrder);
        return new ResponseEntity<>(workOrderResponseDTO, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("current-view-tab")
    public ResponseEntity<Page<WorkOrderResponseDTO>> getWorkOrderForCurrentViewTab(
            @RequestParam MultiValueMap<String, String> filtros,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable
    ) {
        if (keyword != null && !keyword.isEmpty()) {
            filtros.set("keyword", keyword);
        }

        Page<WorkOrder> workOrders = workOrderService.getAllWorkOrdersForCurrentViewTab(filtros, startDate, endDate, pageable);
        Page<WorkOrderResponseDTO> workOrderResponseDTOPage = workOrders.map(WorkOrderResponseDTO::fromEntity);
        return ResponseEntity.ok(workOrderResponseDTOPage);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PLANNING_PRIORITIZATION', 'TECHNICIAN_PLANNING_PRIORITIZATION', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION')")
    @GetMapping("history-view-tab")
    public ResponseEntity<Page<WorkOrderResponseDTO>> getWorkOrderForHistoryViewTab(
            @RequestParam MultiValueMap<String, String> filtros,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable
    ) {
        if (keyword != null && !keyword.isEmpty()) {
            filtros.set("keyword", keyword);
        }

        Page<WorkOrder> workOrders = workOrderService.getAllWorkOrdersForHistoryViewTab(filtros, startDate, endDate, pageable);
        Page<WorkOrderResponseDTO> workOrderResponseDTOPage = workOrders.map(WorkOrderResponseDTO::fromEntity);
        return ResponseEntity.ok(workOrderResponseDTOPage);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION')")
    @PostMapping("set-priority")
    public ResponseEntity<VoidDTO> setPriority(
            @Valid @RequestBody WorkOrderPriorityRequestDTO workOrderPriorityRequestDTO
    ) {
        if (workOrderPriorityRequestDTO.getIsInCascade()) {
            workOrderService.setWorkOrderPriorityInCascade(workOrderPriorityRequestDTO);
        } else {
            workOrderService.setWorkOrderPrioritySwitched(workOrderPriorityRequestDTO);
        }
        return new ResponseEntity<>(new VoidDTO("Work Order updated priority"), HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION')")
    @PostMapping("cancel-work-order/{id}")
    public ResponseEntity<VoidDTO> cancelWorkOrder(@PathVariable("id") Long id) {
        workOrderService.cancelWorkOrder(id);
        return new ResponseEntity<>(new VoidDTO("Work Order canceled"), HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PLANNING_PRIORITIZATION', 'TECHNICIAN_PLANNING_PRIORITIZATION', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION')")
    @GetMapping("work-order-history/{id}")
    public ResponseEntity<Page<HistoryDTO>> getWorkOrderHistory(
            @PathVariable("id") Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @PageableDefault Pageable pageable) {
        Page<HistoryDTO> workOrderHistoryDTOList = workOrderHistoryService.getWorkOrderHistory(id, startDate, endDate, pageable);
        return new ResponseEntity<>(workOrderHistoryDTOList, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PLANNING_PRIORITIZATION', 'TECHNICIAN_PLANNING_PRIORITIZATION', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/get-part-numbers")
    public ResponseEntity<List<PartNumberDTO>> getAllPartNumbers() {
        List<PartNumberDTO> partNumbers = workOrderService.getAvailablePartNumbers();
        return new ResponseEntity<>(partNumbers, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PLANNING_PRIORITIZATION', 'TECHNICIAN_PLANNING_PRIORITIZATION', 'COORDINATOR_PLANNING_PRIORITIZATION', 'MANAGER_PLANNING_PRIORITIZATION', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/get-smt-lines")
    public ResponseEntity<List<SmtLineDTO>> getAllSmtLines() {
        List<SmtLineDTO> smtLines = workOrderService.getAvailableSmtLines();
        return new ResponseEntity<>(smtLines, HttpStatus.OK);
    }
}
