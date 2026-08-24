package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.checklist.ChecklistItensResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ItensChecklistResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ItensChecklistUpdateDTO;
import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.model.ChecklistItens;
import org.mapstruct.*;

import java.util.ArrayList;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ChecklistItensMapper {

    @Mapping(target = "id", source = "id")
    @Mapping(target = "post", source = "post")
    @Mapping(target = "department", source = "department")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "activityTime", source = "activityTime")
    @Mapping(target = "createdBy", source = "createdBy")
    @Mapping(target = "position", source = "position")
    @Mapping(target = "requirements", source = "entity", qualifiedByName = "getRequirements")
    ChecklistItensResponseDTO toResponse(ChecklistItens entity);

    @Mapping(target = "checklistName", ignore = true)
    @Mapping(target = "postName", source = "post.name")
    @Mapping(target = "departmentName", source = "department", qualifiedByName = "departmentDisplayName")
    ItensChecklistResponseDTO toItensChecklistResponse(ChecklistItensResponseDTO checklistItensResponseDTO);

    @Named("departmentDisplayName")
    default String departmentDisplayName(DepartmentDTO dept) {
        if (dept == null) return null;
        return dept.getDescription() != null ? dept.getDescription() : dept.getName();
    }

    // Other mapping methods
    @Named("getRequirements")
    default List<ChecklistItensResponseDTO.ChecklistItensRequirementDTO> getRequirements(ChecklistItens entity) {
        if (entity.getDependentRequirements() == null || entity.getDependentRequirements().isEmpty())
            return new ArrayList<>();
        return entity.getDependentRequirements().stream()
                .map(requirement -> {
                    var dept = requirement.getRequiredChecklistItem().getDepartment();
                    String deptName = dept == null ? null
                            : dept.getDescription() != null ? dept.getDescription() : dept.getName();
                    return new ChecklistItensResponseDTO.ChecklistItensRequirementDTO(
                            requirement.getRequiredChecklistItem().getId(),
                            requirement.getRequiredChecklistItem().getPost().getName(),
                            deptName,
                            requirement.getRequiredChecklistItem().getDescription(),
                            requirement.getRequiredChecklistItem().getPosition()
                    );
                })
                .toList();
    }

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dependentRequirements", ignore = true)
    @Mapping(target = "requiredRequirements", ignore = true)
    @Mapping(target = "resourceItems", ignore = true)
    @Mapping(target = "subItens", ignore = true)
    @Mapping(target = "checklist", ignore = true)
    ChecklistItens toEntity(ItensChecklistUpdateDTO dto);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dependentRequirements", ignore = true)
    @Mapping(target = "requiredRequirements", ignore = true)
    @Mapping(target = "resourceItems", ignore = true)
    @Mapping(target = "subItens", ignore = true)
    @Mapping(target = "checklist", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    void updateEntityFromDto(
            ItensChecklistUpdateDTO dto,
            @MappingTarget ChecklistItens entity
    );
}

