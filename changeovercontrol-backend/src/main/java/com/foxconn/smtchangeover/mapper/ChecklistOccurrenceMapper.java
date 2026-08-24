package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceRequestDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceResponseDTO;
import com.foxconn.smtchangeover.model.ChecklistOccurrence;
import com.foxconn.smtchangeover.model.Department;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface ChecklistOccurrenceMapper {

    @Mapping(target = "checklistOperationResultId", source = "checklistOperationResult.id")
    @Mapping(target = "checklistOperationId", source = "checklistOperationResult.checklistOperation.id")
    @Mapping(target = "checklistItemDescription", source = "checklistOperationResult.checklistItem.description")
    @Mapping(target = "postName", source = "checklistOperationResult.checklistItem.post.name")
    @Mapping(target = "departmentName", source = "checklistOperationResult.checklistItem.department", qualifiedByName = "departmentDisplayName")
    @Mapping(target = "smtLine", source = "checklistOperationResult.checklistOperation.smtLine")
    @Mapping(target = "partNumber", source = "checklistOperationResult.checklistOperation.partNumber")
    @Mapping(target = "woSapNumber", source = "checklistOperationResult.checklistOperation.workOrder.woSapNumber")
    @Mapping(target = "operatorName", ignore = true)
    ChecklistOccurrenceResponseDTO toResponse(ChecklistOccurrence entity);

    @Named("departmentDisplayName")
    default String departmentDisplayName(Department dept) {
        if (dept == null) return null;
        return dept.getName() != null ? dept.getName() : dept.getDescription();
    }

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "checklistOperationResult", ignore = true)
    ChecklistOccurrence toEntity(ChecklistOccurrenceRequestDTO dto);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "checklistOperationResult", ignore = true)
    @Mapping(target = "technique", ignore = true)
    void updateEntityFromDto(ChecklistOccurrenceRequestDTO dto, @MappingTarget ChecklistOccurrence entity);
}
