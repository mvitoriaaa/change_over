package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.checklist.*;
import com.foxconn.smtchangeover.dto.resource.ResourceItemsRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceItemsResponseDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceResponseDTO;
import com.foxconn.smtchangeover.enums.ChecklistChangeState;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CrudChecklistItensService {
    private final PostService postService;
    private final SubItemService subItemService;
    private final ResourceService resourceService;
    private final ChecklistService checklistService;
    private final DepartmentService departmentService;
    private final RequirementsService requirementsService;
    private final ResourceItemsService resourceItemsService;
    private final ChecklistItensService checklistItensService;

    @Transactional
    public ItensChecklistResponseDTO createItensChecklist(ItensChecklistRequestDTO dto) {
        Checklist checklist = checklistService.getChecklistById(dto.getChecklistId());

        checklistService.forbidIfApprover(checklist);
        checklistService.sendStateMachineEvent(checklist, ChecklistChangeState.DRAFT);

        Post post = postService.getPostById(dto.getPostId());
        Department department = departmentService.getDepartmentById(dto.getDepartmentId());

        ItensChecklistResponseDTO responseDTO = checklistItensService.createItensChecklist(dto, checklist, post, department);

        checklistService.growTotalTimeForNewItem(checklist, dto.getActivityTime());

        return responseDTO;
    }

    @Transactional
    public ItensChecklistResponseDTO updateItensChecklist(ItensChecklistUpdateDTO dto) {
        Checklist checklist = checklistService.getChecklistById(dto.getChecklistId());

        checklistService.forbidIfApprover(checklist);
        checklistService.sendStateMachineEvent(checklist, ChecklistChangeState.DRAFT);

        Post post = dto.getPostId() != null ? postService.getPostById(dto.getPostId()) : null;
        Department department = dto.getDepartmentId() != null ? departmentService.getDepartmentById(dto.getDepartmentId()) : null;

        ItensChecklistResponseDTO responseDTO = checklistItensService.updateItensChecklist(dto, post, department);

        checklistService.recalculateTotalTime(checklist);

        return responseDTO;
    }

    @Transactional
    public void deleteChecklistItem(Long checklistItensId) {
        ChecklistItens item = checklistItensService.getChecklistItemById(checklistItensId);

        Checklist checklist = item.getChecklist();

        if (checklist == null) {
            throw new EntityNotFoundException("Item não possui checklist associado.");
        }

        checklistService.forbidIfApprover(checklist);

        checklistService.deleteCommentsByChecklistItem(checklistItensId);
        checklistService.removeItemToChecklist(checklist, item);
        checklistItensService.deleteChecklistItem(item);

        checklistService.recalculateTotalTime(checklist);
    }

    @Transactional
    public ResourceItemsResponseDTO createResourceToChecklistItem(ResourceItemsRequestDTO requestDTO) {
        Resource resource = resourceService.getResourceById(requestDTO.getResourceId());

        ChecklistItens checklistItens = checklistItensService.getChecklistItemById(requestDTO.getChecklistItensId());

        ResourceItems resourceItems = resourceItemsService.createResourceItem(resource, checklistItens, requestDTO);

        checklistService.sendStateMachineEvent(checklistItens.getChecklist(), ChecklistChangeState.DRAFT);

        return ResourceItemsResponseDTO.fromEntity(resourceItems, resource.getDescription());
    }

    public List<SubItensResponseDTO> getSubItensByChecklistItem(Long checklistItemId) {
        return subItemService.getAllSubItemByChecklistItemId(checklistItemId).stream()
                .map(SubItensResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public SubItensResponseDTO createSubItem(SubItemRequestDTO requestDTO) {
        ChecklistItens checklistItens = checklistItensService.getChecklistItemById(requestDTO.getChecklistItemId());

        SubItens subItem = subItemService.createSubItem(checklistItens, requestDTO);

        checklistService.sendStateMachineEvent(checklistItens.getChecklist(), ChecklistChangeState.DRAFT);

        return SubItensResponseDTO.fromEntity(subItem);
    }

    @Transactional
    public void deleteSubItem(Long checklistItemId, Long subItemId) {
        subItemService.deleteSubItem(checklistItemId, subItemId);
    }

    @Transactional
    public ResourceResponseDTO createResource(ResourceRequestDTO requestDTO) {
        return resourceService.createResource(requestDTO);
    }

    public List<ResourceResponseDTO> getAllEnableResources() {
        return resourceService.getAllEnableResources();
    }

    @Transactional
    public void deleteResource(Long resourceId) {
        resourceService.deleteResource(resourceId);
    }

    public List<ResourceItemsResponseDTO> getAllResourcesByChecklistItemId(Long checklistItemId) {
        return resourceItemsService.getAllResourcesByChecklistItemId(checklistItemId).stream()
                .map(ResourceItemsResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public ChecklistItemWithRequirementsDTO createDependencyBetweenChecklistItem(Long blockedChecklistItemId, Long requiredChecklistItemId) {
        ChecklistItens blockedChecklistItem = checklistItensService.getChecklistItemById(blockedChecklistItemId);

        ChecklistItens requiredChecklistItem = checklistItensService.getChecklistItemById(requiredChecklistItemId);

        requirementsService.createDependencyBetweenChecklistItem(blockedChecklistItem, requiredChecklistItem);

        checklistService.recalculateTotalTime(blockedChecklistItem.getChecklist());
        checklistService.sendStateMachineEvent(blockedChecklistItem.getChecklist(), ChecklistChangeState.DRAFT);

        return requirementsService.mapToDTO(blockedChecklistItem);
    }

    public ChecklistItemWithRequirementsDTO getChecklistItemWithRequirements(Long checklistItemId) {
        ChecklistItens checklistItem = checklistItensService.getChecklistItemById(checklistItemId);
        return requirementsService.getChecklistItemWithRequirements(checklistItem);
    }

    @Transactional
    public void deleteDependencyBetweenChecklistItem(Long blockedChecklistItemId, Long requiredChecklistItemId) {
        ChecklistItens blockedChecklistItem = checklistItensService.getChecklistItemById(blockedChecklistItemId);

        requirementsService.deleteRequirement(blockedChecklistItemId, requiredChecklistItemId);

        checklistService.recalculateTotalTime(blockedChecklistItem.getChecklist());
    }

}