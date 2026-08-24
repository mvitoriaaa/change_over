package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.checklist.ChecklistItemWithRequirementsDTO;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.ChecklistItens;
import com.foxconn.smtchangeover.model.Requirements;
import com.foxconn.smtchangeover.repository.RequirementsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;


@Slf4j
@Service
@RequiredArgsConstructor
public class RequirementsService {
    private final RequirementsRepository requirementsRepository;

    public Requirements getRequirementByChecklistItemsIds(Long blockedChecklistItemId, Long requiredChecklistItemId) {
        return requirementsRepository.findByBlockedChecklistItemIdAndRequiredChecklistItemId(
                        blockedChecklistItemId, requiredChecklistItemId)
                .orElseThrow(() -> new EntityNotFoundException("Requirement com os IDs fornecidos não encontrado."));
    }


    @Transactional
    public void deleteRequirement(Long blockedChecklistItemId, Long requiredChecklistItemId) {
        Requirements requirement = getRequirementByChecklistItemsIds(blockedChecklistItemId, requiredChecklistItemId);
        requirementsRepository.deleteRequirementById(requirement.getId());
    }

    @Transactional
    public Requirements createDependencyBetweenChecklistItem(ChecklistItens blockedChecklistItem, ChecklistItens requiredChecklistItem) {
        if (blockedChecklistItem.equals(requiredChecklistItem)) {
            throw new IllegalArgumentException("Auto-dependência não é permitida.");
        }

        if (validateNoCyclicDependency(requiredChecklistItem, blockedChecklistItem, new HashSet<>())) {
            throw new IllegalArgumentException("Ciclo detectado: O item " + requiredChecklistItem.getId() + " já é um requisito (direto ou indireto) de " + blockedChecklistItem.getId());
        }

        if (requirementsRepository.existsByBlockedChecklistItemAndRequiredChecklistItem(blockedChecklistItem, requiredChecklistItem)) {
            throw new IllegalArgumentException("Esta dependência direta já existe.");
        }

        Requirements requirement = createRequirements(blockedChecklistItem, requiredChecklistItem);

        return requirementsRepository.save(requirement);
    }

    public ChecklistItemWithRequirementsDTO getChecklistItemWithRequirements(ChecklistItens checklistItem) {
        return mapToDTO(checklistItem);
    }

    private Requirements createRequirements(ChecklistItens blockedChecklistItem, ChecklistItens requiredChecklistItem) {
        return Requirements.builder()
                .blockedChecklistItem(blockedChecklistItem)
                .requiredChecklistItem(requiredChecklistItem)
                .build();
    }

    private boolean validateNoCyclicDependency(ChecklistItens current, ChecklistItens target, Set<Long> visited) {
        if (current.getId().equals(target.getId())) {
            return true;
        }

        if (visited.contains(current.getId())) {
            return false;
        }

        visited.add(current.getId());

        return requirementsRepository.findAllByBlockedChecklistItem(current)
                .stream()
                .anyMatch(req -> validateNoCyclicDependency(req.getRequiredChecklistItem(), target, visited));
    }

    public ChecklistItemWithRequirementsDTO mapToDTO(ChecklistItens entity) {
        List<ChecklistItemWithRequirementsDTO.RequirementDTO> dtos = entity.getDependentRequirements()
                .stream()
                .map(req -> ChecklistItemWithRequirementsDTO.RequirementDTO.builder()
                        .idItem(req.getRequiredChecklistItem().getId())
                        .description(req.getRequiredChecklistItem().getDescription())
                        .build())
                .toList();

        return ChecklistItemWithRequirementsDTO.builder()
                .idItem(entity.getId())
                .requirements(dtos)
                .build();
    }

    @Transactional
    public void copyRequirements(Checklist oldChecklist, Map<Long, ChecklistItens> itemMap) {
        List<ChecklistItens> oldChecklistItems = oldChecklist.getChecklistItens();

        oldChecklistItems
                .forEach(oldItem -> {
                    Set<Requirements> oldRequirements = oldItem.getDependentRequirements();

                    oldRequirements.forEach(requirement -> {
                        createDependencyBetweenChecklistItem(
                                itemMap.get(oldItem.getId())
                                , itemMap.get(requirement.getRequiredChecklistItem().getId())
                        );
                    });
                });
    }
}