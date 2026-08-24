package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.checklist.CheckListOperationResultOperatorDTO;
import com.foxconn.smtchangeover.model.ChecklistOperationResultOperator;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ChecklistOperationResultOperatorMapper {
    @Mapping(target = "id", source = "id")
    @Mapping(target = "time", source = "time")
    @Mapping(target = "operatorId", source = "operatorId")
    @Mapping(target = "operatorName", source = "operatorName")
    @Mapping(target = "value", source = "value")
    @Mapping(target = "action", source = "action")
    CheckListOperationResultOperatorDTO toResponseDTO(ChecklistOperationResultOperator entity);
}
