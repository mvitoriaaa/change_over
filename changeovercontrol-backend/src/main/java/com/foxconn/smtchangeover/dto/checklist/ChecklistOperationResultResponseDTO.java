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
public class ChecklistOperationResultResponseDTO {
    private Long id;
    private LocalDateTime endTime;
    private LocalDateTime startTime;
    private String value;
    private ChecklistItemResumeDTO checklistItem;
    private Set<CheckListOperationResultReportResponseDTO> resultReports;
    private Set<CheckListOperationResultOperatorDTO> operators;
    private boolean autoEscalation;
}
