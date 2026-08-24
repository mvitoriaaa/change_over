package com.foxconn.smtchangeover.dto.checklist;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebsocketUpdateTaskChecklistDTO {
    private Long id;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String value;
    private ChecklistItemResumeDTO checklistItem;
    private Set<CheckListOperationResultOperatorDTO> operators;
    private String operatorId;
}
