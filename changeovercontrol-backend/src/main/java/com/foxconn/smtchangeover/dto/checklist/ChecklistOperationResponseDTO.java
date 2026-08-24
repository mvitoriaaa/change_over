package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderResumeResponseDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChecklistOperationResponseDTO {
    private Long id;
    private WorkOrderResumeResponseDTO workOrder;
    private ChecklistResponseDTO checklist;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private LocalDateTime createdAt;
    private Long delayTime;
    private Integer totalItems;
    private Integer completedItems;
    private ArrayList<String> step;
    private String currentLocation;
    private Long totalTime;
    private Long occurrencesCount;
}
