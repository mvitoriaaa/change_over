package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderResumeResponseDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChecklistOperationWithItemsResponseDTO {
    private Long id;
    private WorkOrderResumeResponseDTO workOrder;
    private ChecklistWithItemsResponseDTO checklist;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private String type;
    private LocalDateTime createdAt;
    private List<ChecklistOperationResultResponseDTO> results;
    private Long totalTime;
    private String flowTitle;
    private List<DepartmentSummaryDTO> departmentSummary;
    private List<AutoScaleParticipantDTO> autoScaleParticipants;
}

