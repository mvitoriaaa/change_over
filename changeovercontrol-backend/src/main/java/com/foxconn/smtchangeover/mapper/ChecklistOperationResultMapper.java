package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResultResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.WebsocketStartTaskChecklistDTO;
import com.foxconn.smtchangeover.dto.checklist.WebsocketUpdateTaskChecklistDTO;
import com.foxconn.smtchangeover.model.ChecklistOperationResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(
        componentModel = "spring",
        uses = {
            ChecklistOperationResultOperatorMapper.class,
            ChecklistOperationResultReportMapper.class
        }
)
public interface ChecklistOperationResultMapper {
    @Mapping(target = "id", source = "id")
    @Mapping(target = "startTime", source = "startTime")
    @Mapping(target = "endTime", source = "endTime")
    @Mapping(target = "value", source = "value")
    @Mapping(target = "resultReports", source = "resultReports")
    @Mapping(target = "operators", source = "operators")
    @Mapping(target = "checklistItem", source = "checklistItem")
    ChecklistOperationResultResponseDTO toResponseDTO(ChecklistOperationResult entity);

    @Mapping(target = "id", source = "entity.id")
    @Mapping(target = "startTime", source = "entity.startTime")
    @Mapping(target = "checklistItem", source = "entity.checklistItem")
    @Mapping(target = "operators", source = "entity.operators")
    @Mapping(target = "operatorId", source = "operatorId")
    WebsocketStartTaskChecklistDTO toStartWebsocketDTO(ChecklistOperationResult entity, String operatorId);

    @Mapping(target = "id", source = "entity.id")
    @Mapping(target = "startTime", source = "entity.startTime")
    @Mapping(target = "endTime", source = "entity.endTime")
    @Mapping(target = "value", source = "entity.value")
    @Mapping(target = "checklistItem", source = "entity.checklistItem")
    @Mapping(target = "operators", source = "entity.operators")
    @Mapping(target = "operatorId", source = "operatorId")
    WebsocketUpdateTaskChecklistDTO toUpdateWebsocketDTO(ChecklistOperationResult entity, String operatorId);

    List<ChecklistOperationResultResponseDTO> toResponseDTOList(List<ChecklistOperationResult> entities);

}