package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IRegisterController;
import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.dto.register.lineSmt.LineSmtRequestDTO;
import com.foxconn.smtchangeover.dto.register.lineSmt.LineSmtResponseDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceResponseDTO;
import com.foxconn.smtchangeover.mapper.FlowMapper;
import com.foxconn.smtchangeover.model.Flow;
import com.foxconn.smtchangeover.model.LineSmt;
import com.foxconn.smtchangeover.service.LineSmtService;
import com.foxconn.smtchangeover.service.RegisterService;
import com.foxconn.smtchangeover.service.ResourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/register")
@RequiredArgsConstructor
@Slf4j
public class RegisterController implements IRegisterController {
    private final RegisterService registerService;
    private final LineSmtService lineSmtService;
    private final FlowMapper flowMapper;
    private final ResourceService resourceService;

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'TECHNICIAN_RESOURCE_MANAGEMENT', 'COORDINATOR_RESOURCE_MANAGEMENT', 'MANAGER_RESOURCE_MANAGEMENT')")
    @PostMapping("/smtLine")
    public ResponseEntity<LineSmtResponseDTO> createLineSmt
            (@Valid @RequestBody
             LineSmtRequestDTO lineSmtRequestDTO) {

        LineSmt createLineSmt = lineSmtService.createSmtLine(lineSmtRequestDTO);
        LineSmtResponseDTO lineSmtResponseDTO = LineSmtResponseDTO.fromEntity(createLineSmt);

        return new ResponseEntity<>(lineSmtResponseDTO, HttpStatus.CREATED);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/smtLine")
    public ResponseEntity<List<LineSmt>> getLineSmt() {
        List<LineSmt> lines = lineSmtService.getAllLineSmt();
        return ResponseEntity.ok(lines);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/approvalFlow")
    public ResponseEntity<List<FlowDTO.ResponseWithItems>> getApprovalFlow(
            @RequestParam(name = "onlyWithRegistrations", required = false, defaultValue = "false") boolean onlyWithRegistrations,
            @RequestParam(name = "useTo", required = false) UseToEnum useTo,
            @RequestParam(name = "onlyEnabled", defaultValue = "false") boolean onlyEnabled
    ) {
        List<Flow> flows;
        UseToEnum effectiveUseTo = useTo != null ? useTo : UseToEnum.CHECKLIST;

        if (onlyWithRegistrations) {
            flows = registerService.getAllApprovalFlowWithRegistrations(effectiveUseTo, onlyEnabled);
        } else if (useTo != null || onlyEnabled) {
            flows = registerService.getAllFlowsByUseTo(effectiveUseTo, onlyEnabled);
        } else {
            flows = registerService.getAllApprovalFlow();
        }

        List<FlowDTO.ResponseWithItems> dtos = flows.stream()
                .map(flowMapper::toResponseWithItemsDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_RESOURCE_MANAGEMENT', 'MANAGER_RESOURCE_MANAGEMENT')")
    @PostMapping("/resource")
    public ResponseEntity<ResourceResponseDTO> createResource(@Valid @RequestBody ResourceRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceService.createResource(dto));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/resource")
    public ResponseEntity<Page<ResourceResponseDTO>> searchResource(
            @RequestParam(required = false, defaultValue = "") String description,
            Pageable pageable) {
        return ResponseEntity.ok(resourceService.searchByDescription(description, pageable));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'TECHNICIAN_RESOURCE_MANAGEMENT', 'COORDINATOR_RESOURCE_MANAGEMENT', 'MANAGER_RESOURCE_MANAGEMENT')")
    @PatchMapping("/resource/toggle-enable/{id}")
    public ResponseEntity<ResourceResponseDTO> toggleResourceEnable(@PathVariable Long id) {
        return ResponseEntity.ok(resourceService.toggleEnable(id));
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'TECHNICIAN_RESOURCE_MANAGEMENT', 'COORDINATOR_RESOURCE_MANAGEMENT', 'MANAGER_RESOURCE_MANAGEMENT')")
    @PutMapping("/resource/{id}")
    public ResponseEntity<ResourceResponseDTO> updateResource(
            @PathVariable Long id,
            @Valid @RequestBody ResourceRequestDTO dto) {
        return ResponseEntity.ok(resourceService.updateDescription(id, dto));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/resource/disabled")
    public ResponseEntity<Page<ResourceResponseDTO>> listDisabledResources(
            @RequestParam(required = false, defaultValue = "") String description,
            Pageable pageable) {
        return ResponseEntity.ok(resourceService.listDisabled(description, pageable));
    }

}
