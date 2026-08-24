
package com.foxconn.smtchangeover.dto.assemblyView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.dto.workOrder.WorkOrderResponseDTO;
import com.foxconn.smtchangeover.enums.AssemblyStatus;
import com.foxconn.smtchangeover.model.AssemblyUnifiedView;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssemblyViewResponseDTO {

    @JsonProperty("id")
    private String id;

    @Enumerated(EnumType.STRING)
    @JsonProperty("assemblyStatus")
    private AssemblyStatus assemblyStatus;

    @JsonProperty("materialReceivedPercentage")
    private String materialReceivedPercentage;

    @JsonProperty("standardCycleTime")
    private Integer standardCycleTime;

    @JsonProperty("startTime")
    private LocalDateTime startTime;

    @JsonProperty("endTime")
    private LocalDateTime endTime;

    @JsonProperty("startedBy")
    private String startedBy;

    @JsonProperty("finishedBy")
    private String finishedBy;

    @JsonProperty("justification")
    private String justification;

    @JsonProperty("doubleCheckPercentage")
    private Integer doubleCheckPercentage;

    @JsonProperty("uploadedAt")
    private LocalDateTime uploadedAt;

    @JsonProperty("separationCompleted")
    private Boolean separationCompleted;

    @JsonProperty("checklistStatus")
    private String checklistStatus;

    private WorkOrderResponseDTO workOrder;

    public static AssemblyViewResponseDTO fromView(AssemblyUnifiedView view) {
        return AssemblyViewResponseDTO.builder()
                .id(view.getRowId())
                .workOrder(WorkOrderResponseDTO.fromEntity(view.getWorkOrder()))
                .assemblyStatus(view.getAssemblyStatus())
                .materialReceivedPercentage(view.getMaterialReceivedDisplay())
                .standardCycleTime(view.getStandardCycleTime())
                .startTime(view.getStartTime())
                .endTime(view.getEndTime())
                .startedBy(view.getStartedBy())
                .finishedBy(view.getFinishedBy())
                .justification(view.getJustification())
                .doubleCheckPercentage(view.getDoubleCheckPercentage())
                .uploadedAt(view.getUploadedAt())
                .separationCompleted(view.isSeparationCompleted())
                .checklistStatus(view.getChecklistStatus())
                .build();
    }
}