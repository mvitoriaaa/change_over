package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.checklist.CheckListOperationResultReportResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.WebsocketCreateTaskChecklistReportDTO;
import com.foxconn.smtchangeover.model.ChecklistOperationResultReport;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ChecklistOperationResultReportMapper {
    @Mapping(target = "id", source = "id")
    @Mapping(target = "report", source = "report")
    @Mapping(target = "checklistOperationResult", source = "checklistOperationResult")
    @Mapping(target = "time", source = "time")
    CheckListOperationResultReportResponseDTO toResponseDTO(ChecklistOperationResultReport entity);

    @Mapping(target = "id", source = "entity.id")
    @Mapping(target = "report", source = "entity.report")
    @Mapping(target = "checklistOperationResult", source = "entity.checklistOperationResult")
    @Mapping(target = "time", source = "entity.time")
    @Mapping(target = "operatorId", source = "operatorId")
    WebsocketCreateTaskChecklistReportDTO toWebsocketDTO(ChecklistOperationResultReport entity, String operatorId);

    List<CheckListOperationResultReportResponseDTO> toResponseDTOList(List<ChecklistOperationResultReport> entities);

}