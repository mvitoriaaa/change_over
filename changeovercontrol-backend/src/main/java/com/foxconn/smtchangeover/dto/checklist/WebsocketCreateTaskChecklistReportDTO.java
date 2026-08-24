package com.foxconn.smtchangeover.dto.checklist;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebsocketCreateTaskChecklistReportDTO {
    private Long id;
    private String report;
    private ChecklistOperationResultResumeDTO checklistOperationResult;
    private String operatorId;
    private LocalDateTime time;
}
