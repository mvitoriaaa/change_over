package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationEndDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationWithItemsResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistWithItemsResponseDTO;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.ChecklistOperation;
import com.foxconn.smtchangeover.model.ChecklistOperationResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.ArrayList;
import java.util.List;

@Mapper(
        componentModel = "spring",
        uses = {
                ChecklistOperationResultOperatorMapper.class,
                ChecklistOperationResultMapper.class,
                ChecklistOperationResultReportMapper.class,
                ChecklistItensMapper.class
        }
)
public interface ChecklistOperationMapper {
    @Mapping(target = "id", source = "id")
    @Mapping(target = "checklist", source = "checklist")
    @Mapping(target = "workOrder", source = "workOrder")
    @Mapping(target = "startTime", source = "startTime")
    @Mapping(target = "endTime", source = "endTime")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(
            target = "totalItems",
            source = "entity",
            qualifiedByName = "calculateTotalItems"
    )
    @Mapping(
            target = "completedItems",
            source = "entity",
            qualifiedByName = "calculateCompletedItems"
    )
    @Mapping(
            target = "step",
            source = "entity",
            qualifiedByName = "checklistStep"
    )
    ChecklistOperationResponseDTO toResponseDTO(ChecklistOperation entity);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "checklist", source = "checklist")
    @Mapping(target = "workOrder", source = "workOrder")
    @Mapping(target = "startTime", source = "startTime")
    @Mapping(target = "endTime", source = "endTime")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "type", source = "type")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "results", source = "results")
    @Mapping(target = "totalTime", source = "totalTime")
    ChecklistOperationWithItemsResponseDTO toResponseWithItemsDTO(ChecklistOperation entity);

    @Mapping(target = "itensChecklist", source = "checklistItens")
    @Mapping(target = "uploadedAt", source = "updatedAt")
    @Mapping(target = "startDate", ignore = true)
    @Mapping(target = "endDate", ignore = true)
    ChecklistWithItemsResponseDTO toChecklistWithItemsDTO(Checklist entity);

    List<ChecklistOperationResponseDTO> toResponseDTOList(List<ChecklistOperation> entities);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "startTime", source = "startTime")
    @Mapping(target = "endTime", source = "endTime")
    @Mapping(target = "status", source = "status")
    @Mapping(
            target = "totalItems",
            source = "entity",
            qualifiedByName = "calculateTotalItems"
    )
    @Mapping(
            target = "completedItems",
            source = "entity",
            qualifiedByName = "calculateCompletedItems"
    )
    ChecklistOperationEndDTO toWebsocketEndDTO(ChecklistOperation entity);

    @Named("calculateTotalItems")
    default Integer calculateTotalItems(ChecklistOperation entity) {
        if (entity.getChecklist() == null) return 0;

        return entity.getChecklist().getChecklistItens().size();
    }

    @Named("calculateCompletedItems")
    default Integer calculateCompletedItems(ChecklistOperation entity) {
        Integer count = 0;

        for (ChecklistOperationResult result : entity.getResults()) {
            if (result.getStartTime() != null && result.getEndTime() != null) {
                count++;
            }
        }

        return count;
    }

    @Named("checklistStep")
    default ArrayList<String> getCurrentStep(ChecklistOperation entity) {
        ArrayList<String> steps = new ArrayList<>();

        String lastStep = "";
        Long position = 0L;

        for (ChecklistOperationResult result : entity.getResults()) {
            if (result.getStartTime() == null && result.getEndTime() == null) continue;
            if (result.getStartTime() != null && result.getEndTime() == null) {
                steps.add(String.format("%s - %s", result.getChecklistItem().getPost().getName(), result.getChecklistItem().getDepartment().getName()));
                continue;
            }
            if (result.getChecklistItem().getPosition()> position) {
                lastStep = String.format("%s - %s", result.getChecklistItem().getPost().getName(), result.getChecklistItem().getDepartment().getName());
                position = result.getChecklistItem().getPosition();
            }
        }

        if(steps.isEmpty()){
            if(lastStep.isEmpty()) steps.add("Início das Atividades");
            else steps.add(lastStep);

        }

        return steps;
    }
}