package com.foxconn.smtchangeover.dto.assembly;

import com.foxconn.smtchangeover.model.Assembly;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AssemblyResponseDTO {
    private Long id;
    private String status;
    private Integer materialReceivedPercentage;
    private Integer standardCycleTime;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String startedBy;
    private String finishedBy;
    private String justification;
    private WorkOrderDTO workOrder;
    private Integer doubleCheckPercentage;

    @Data
    @Builder
    public static class WorkOrderDTO {
        private Long id;
        private String woNumber;
        private String woSapNumber;
        private String partNumber;
        private Integer priority;
        private String smtLine;
    }

    public static AssemblyResponseDTO fromEntity(Assembly assembly) {
        return AssemblyResponseDTO.builder()
                .id(assembly.getId())
                .status(assembly.getStatus().name())
                .materialReceivedPercentage(assembly.getMaterialReceivedPercentage())
                .standardCycleTime(assembly.getStandardCycleTime())
                .startTime(assembly.getStartTime())
                .endTime(assembly.getEndTime())
                .startedBy(assembly.getStartedBy())
                .finishedBy(assembly.getFinishedBy())
                .doubleCheckPercentage(assembly.getDoubleCheckPercentage())
                .justification(assembly.getJustification())
                .workOrder(WorkOrderDTO.builder()
                        .id(assembly.getWorkOrder().getId())
                        .woNumber(assembly.getWorkOrder().getWoNumber())
                        .woSapNumber(assembly.getWorkOrder().getWoSapNumber())
                        .partNumber(assembly.getWorkOrder().getPartNumber())
                        .priority(assembly.getWorkOrder().getPriority())
                        .smtLine(assembly.getWorkOrder().getSmtLine())
                        .build())
                .build();
    }
}