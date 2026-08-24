package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IFlowController;
import com.foxconn.smtchangeover.dto.flow.FlowCreateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.UseToDTO;
import com.foxconn.smtchangeover.dto.UserResponsibilityDTO;
import com.foxconn.smtchangeover.dto.flow.FlowUpdateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowWithDepartmentsAndItemsResponseDTO;
import com.foxconn.smtchangeover.filterTerms.FlowFilterTerms;
import com.foxconn.smtchangeover.dto.WahaGroupDTO;
import com.foxconn.smtchangeover.service.FlowService;
import com.foxconn.smtchangeover.service.WhatsAppNotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/flow")
@RequiredArgsConstructor
@Slf4j
public class FlowController implements IFlowController {
    private final FlowService flowService;
    private final WhatsAppNotificationService whatsAppNotificationService;

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping
    public ResponseEntity<Page<FlowWithDepartmentsAndItemsResponseDTO>> getAllFlows(
            @ParameterObject
            FlowFilterTerms filters,

            @ParameterObject
            Pageable pageable
    ) {
        Page<FlowWithDepartmentsAndItemsResponseDTO> page = flowService.getAllFlows(pageable, filters);
        return ResponseEntity.ok(page);
    }

//    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/{id}")
    public ResponseEntity<FlowDTO.ResponseWithItems> getFlowWithItensById(@PathVariable(name = "id") Long id) {
        FlowDTO.ResponseWithItems response = flowService.getFlowWithItensById(id);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping
    public ResponseEntity<FlowDTO.ResponseWithItems> createFlow(
            @Valid @RequestBody FlowCreateWithItemsRequestDTO request
    ) {
        FlowDTO.ResponseWithItems response = flowService.createFlow(request);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PutMapping("/{id}")
    public ResponseEntity<FlowDTO.ResponseWithItems> updateFlow(
            @PathVariable(name = "id") Long id,
            @RequestBody FlowUpdateWithItemsRequestDTO updateRequest
    ) {
        FlowDTO.ResponseWithItems response = flowService.updateFlow(updateRequest, id);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFlow(@PathVariable(name = "id") Long id) {
        flowService.deleteFlow(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/use-to-list")
    public ResponseEntity<List<UseToDTO>> getUseToList(
            @RequestParam(required = true, name = "isChecklist") Boolean isChecklist
    ) {
        List<UseToDTO> useToDTOs = flowService.getAllUseTo(isChecklist);
        return ResponseEntity.ok(useToDTOs);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/responsibility-list")
    public ResponseEntity<List<UserResponsibilityDTO>> getUserResponsibilityList(
            @RequestParam(required = true, name = "isChecklist") Boolean isChecklist
    ) {
        List<UserResponsibilityDTO> responsibiliyList = flowService.getAllResponsibility(isChecklist);
        return ResponseEntity.ok(responsibiliyList);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/{id}/history")
    public ResponseEntity<Page<HistoryDTO>> getFlowHistory(
            @PathVariable(name = "id") Long id,
            Pageable pageable
    ) {
        Page<HistoryDTO> history = flowService.getFlowHistory(id, pageable);
        return ResponseEntity.ok(history);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_AUTO_ESCALATION', 'MANAGER_AUTO_ESCALATION')")
    @GetMapping("/waha-groups")
    public ResponseEntity<List<WahaGroupDTO>> getWahaGroups() {
        return ResponseEntity.ok(whatsAppNotificationService.getGroups());
    }
}