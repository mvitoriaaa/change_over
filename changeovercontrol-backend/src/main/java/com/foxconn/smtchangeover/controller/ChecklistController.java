package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IChecklistController;
import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.checklist.*;
import com.foxconn.smtchangeover.dto.resource.ResourceItemsRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceItemsResponseDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceResponseDTO;
import com.foxconn.smtchangeover.history.ChecklistHistoryService;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.Post;
import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.service.*;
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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/checklist")
@RequiredArgsConstructor
@Slf4j
public class ChecklistController implements IChecklistController {
    private final ChecklistService checklistService;
    private final ChecklistHistoryService checklistHistoryService;
    private final CrudChecklistItensService crudChecklistItensService;
    private final PostService postService;
    private final DepartmentService departmentService;
    private final ResourceItemsService resourceItemsService;


    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PutMapping("/status/{id}")
    public ResponseEntity<ChecklistResponseDTO> updateStatus(@PathVariable("id") Long id, @RequestParam("enable") Boolean enable) {
        ChecklistResponseDTO updatedChecklist = checklistService.updateEnable(id, enable);
        return ResponseEntity.ok(updatedChecklist);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/filter")
    public ResponseEntity<Page<ChecklistResponseDTO>> filterChecklists(
            @RequestParam(required = false) List<String> templateNames,
            @RequestParam(required = false) List<String> status,
            @RequestParam(required = false) Boolean enable,
            Pageable pageable
    ) {
        MultiValueMap<String, String> filters = new LinkedMultiValueMap<>();

        if (templateNames != null && !templateNames.isEmpty()) {
            filters.put("templateNames", templateNames);
        }
        if (status != null && !status.isEmpty()) {
            filters.put("status", status);
        }
        if (enable != null) {
            filters.add("enable", enable.toString());
        }

        Page<ChecklistResponseDTO> response = checklistService.getFilteredChecklists(filters, pageable);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PutMapping("/template-name")
    public ResponseEntity<ChecklistResponseDTO> updateChecklistTemplateName(
            @RequestBody ChecklistPartialUpdateDTO dto) {
        ChecklistResponseDTO response = checklistService.updateTemplateName(dto);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/{id}")
    public ResponseEntity<ItensChecklistSummaryResponseDTO> findChecklistWithItens(@PathVariable("id") Long id) {
        ItensChecklistSummaryResponseDTO dto = checklistService.findChecklistWithItens(id);
        return ResponseEntity.ok(dto);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/approved-templates")
    public ResponseEntity<List<ChecklistResponseDTO>> findApprovedTemplates() {
        List<ChecklistResponseDTO> dto = checklistService.findApprovedTemplates();
        return ResponseEntity.ok(dto);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PutMapping("/{checklistId}/approval/{approvalId}")
    public ResponseEntity<ItensChecklistSummaryResponseDTO> setChecklistApproval(@PathVariable("checklistId") Long checklistId, @PathVariable("approvalId") Long approvalId) {
        ItensChecklistSummaryResponseDTO response = checklistService.setFlowToChecklist(checklistId, approvalId);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/posts")
    public ResponseEntity<List<Post>> getPosts() {
        List<Post> posts = postService.getAllPosts();
        return ResponseEntity.ok(posts);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentDTO>> getDepartments() {
        List<DepartmentDTO> departments = departmentService.getAllDepartments().stream()
                .map(d -> DepartmentDTO.builder()
                        .id(d.getId())
                        .name(d.getName())
                        .description(d.getDescription())
                        .build())
                .toList();
        return ResponseEntity.ok(departments);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/approvals")
    public ResponseEntity<List<UserRegistration>> getChecklistApprovals() {
        return ResponseEntity.ok(null);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping()
    public ResponseEntity<Checklist> createChecklist(
            @Valid @RequestBody ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> dto
    ) {
        Checklist checklistCriado = checklistService.createChecklist(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(checklistCriado);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PatchMapping("pending/{checklistId}")
    public ResponseEntity<ChecklistResponseDTO> updateChecklistPending(
            @PathVariable("checklistId") Long checklistId
    ) {
        ChecklistResponseDTO checklistResponseDTO = checklistService.pendingChecklist(checklistId);
        return ResponseEntity.status(HttpStatus.CREATED).body(checklistResponseDTO);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/history/{id}")
    public ResponseEntity<Page<HistoryDTO>> getChecklistHistory(
            @PathVariable("id") Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,

            @PageableDefault(sort = "revisionDate", direction = Sort.Direction.DESC, page = 0, size = 10)
            Pageable pageable
    ) {
        Page<HistoryDTO> history = checklistHistoryService.getChecklistHistory(id, startDate, endDate, pageable);
        return ResponseEntity.ok(history);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping("/duplicate/{id}")
    public ResponseEntity<ChecklistFullDTO> duplicateChecklist(@PathVariable("id") Long id) {
        ChecklistFullDTO duplicatedChecklist = checklistService.duplicateChecklist(id);
        return ResponseEntity.ok(duplicatedChecklist);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping("/resource")
    public ResponseEntity<ResourceResponseDTO> createResource(
            @Valid @RequestBody ResourceRequestDTO requestDTO) {

        ResourceResponseDTO newResource = crudChecklistItensService.createResource(requestDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(newResource);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @DeleteMapping("/resource/{id}")
    public ResponseEntity<Void> deleteResource(@PathVariable("id") Long id) {
        crudChecklistItensService.deleteResource(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/resource-items/{checklistItemId}")
    public ResponseEntity<List<ResourceItemsResponseDTO>> getResourceItemsByChecklistItem(
            @PathVariable("checklistItemId") Long checklistItemId) {

        List<ResourceItemsResponseDTO> resourceItems = crudChecklistItensService.getAllResourcesByChecklistItemId(checklistItemId);

        return ResponseEntity.ok(resourceItems);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @DeleteMapping("/resource-items/{resourceItemId}")
    public ResponseEntity<Void> deleteResourceItem(@PathVariable("resourceItemId") Long resourceItemId) {
        resourceItemsService.deleteResourceItem(resourceItemId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/resource")
    public ResponseEntity<List<ResourceResponseDTO>> getAllResources() {
        List<ResourceResponseDTO> resources = crudChecklistItensService.getAllEnableResources();

        return ResponseEntity.ok(resources);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping("/resource/item")
    public ResponseEntity<ResourceItemsResponseDTO> createResourceItems(
            @Valid @RequestBody ResourceItemsRequestDTO requestDTO) {

        ResourceItemsResponseDTO createdResourceItems = crudChecklistItensService.createResourceToChecklistItem(requestDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(createdResourceItems);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping("/sub-itens")
    public ResponseEntity<SubItensResponseDTO> associateSubItemToChecklistItem(
            @Valid @RequestBody SubItemRequestDTO requestDTO) {

        SubItensResponseDTO subItem = crudChecklistItensService.createSubItem(requestDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(subItem);
    }


    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/sub-itens/{checklistItemId}")
    public ResponseEntity<List<SubItensResponseDTO>> getSubItensByChecklistItem(
            @PathVariable("checklistItemId") Long checklistItemId) {

        List<SubItensResponseDTO> subItens = crudChecklistItensService.getSubItensByChecklistItem(checklistItemId);

        return ResponseEntity.ok(subItens);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @DeleteMapping("/sub-itens/{checklistItemId}/{subItemId}")
    public ResponseEntity<Void> deleteSubItemFromChecklistItem(
            @PathVariable("checklistItemId") Long checklistItemId,
            @PathVariable("subItemId") Long subItemId) {

        crudChecklistItensService.deleteSubItem(checklistItemId, subItemId);

        return ResponseEntity.noContent().build();
    }


    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping("/requirements/{dependentChecklistItemId}/{requiredChecklistItemId}")
    public ResponseEntity<ChecklistItemWithRequirementsDTO> associateRequirement(
            @PathVariable("dependentChecklistItemId") Long dependentChecklistItemId,
            @PathVariable("requiredChecklistItemId") Long requiredChecklistItemId) {

        ChecklistItemWithRequirementsDTO response = crudChecklistItensService.createDependencyBetweenChecklistItem(dependentChecklistItemId, requiredChecklistItemId);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/requirements/itens/{checklistItemId}")
    public ResponseEntity<ChecklistItemWithRequirementsDTO> getChecklistItemWithRequirements(
            @PathVariable("checklistItemId") Long checklistItemId) {

        ChecklistItemWithRequirementsDTO response = crudChecklistItensService.getChecklistItemWithRequirements(checklistItemId);

        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @DeleteMapping("/requirements/{dependentChecklistItemId}/{requiredChecklistItemId}")
    public ResponseEntity<Void> deleteRequirement(
            @PathVariable("dependentChecklistItemId") Long dependentChecklistItemId,
            @PathVariable("requiredChecklistItemId") Long requiredChecklistItemId) {
        crudChecklistItensService.deleteDependencyBetweenChecklistItem(dependentChecklistItemId, requiredChecklistItemId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping("/itens")
    public ResponseEntity<ItensChecklistResponseDTO> createItensChecklist(
            @Valid @RequestBody ItensChecklistRequestDTO dto) {
        ItensChecklistResponseDTO response = crudChecklistItensService.createItensChecklist(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PutMapping("/itens")
    public ResponseEntity<ItensChecklistResponseDTO> updateItensChecklist(
            @Valid @RequestBody ItensChecklistUpdateDTO dto) {
        ItensChecklistResponseDTO response = crudChecklistItensService.updateItensChecklist(dto);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @DeleteMapping("/itens/{id}")
    public ResponseEntity<Void> deleteItensChecklist(@PathVariable Long id) {
        crudChecklistItensService.deleteChecklistItem(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PatchMapping("/{id}/observation")
    public ResponseEntity<Void> updateObservation(@PathVariable Long id, @RequestBody Map<String, String> requestBody) {
        String observation = requestBody.get("observation");
        checklistService.updateObservation(id, observation);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @PostMapping("/itens/comments/{checklistItemId}")
    public ResponseEntity<CommentsItensResponseDTO> addComment(
            @PathVariable Long checklistItemId,
            @Valid @RequestBody CommentsItensRequestDTO requestDTO) {
        CommentsItensResponseDTO response = checklistService.addCommentToChecklistItem(checklistItemId, requestDTO.getComment());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @GetMapping("/itens/comments/{checklistItemId}")
    public ResponseEntity<List<CommentsItensResponseDTO>> getComments(@PathVariable Long checklistItemId) {
        List<CommentsItensResponseDTO> comments = checklistService.getCommentsByChecklistItem(checklistItemId);
        return ResponseEntity.ok(comments);
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @DeleteMapping("/itens/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable Long commentId) {
        checklistService.deleteComment(commentId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_CHECKLIST_MANAGEMENT', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT')")
    @DeleteMapping("/itens/comments/item/{checklistItemId}")
    public ResponseEntity<Void> deleteCommentsByChecklistItem(@PathVariable Long checklistItemId) {
        checklistService.deleteCommentsByChecklistItem(checklistItemId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/distinct-part-numbers")
    public ResponseEntity<List<String>> getDistinctPartNumbers() {
        return ResponseEntity.ok(checklistService.getDistinctPartNumbers());
    }

    @PreAuthorize("hasAnyAuthority('ADMIN', 'TECHNICIAN_CHECKLIST_MANAGEMENT', 'COORDINATOR_CHECKLIST_MANAGEMENT', 'MANAGER_CHECKLIST_MANAGEMENT', 'OPERATOR_CHECKLIST_OPERATOR', 'TECHNICIAN_CHECKLIST_OPERATOR', 'COORDINATOR_CHECKLIST_OPERATOR', 'MANAGER_CHECKLIST_OPERATOR')")
    @GetMapping("/distinct-template-names")
    public ResponseEntity<List<String>> getDistinctTemplateNames(@RequestParam(defaultValue = "true") boolean enable) {
        return ResponseEntity.ok(checklistService.getDistinctTemplateNames(enable));
    }
}
