package com.foxconn.smtchangeover.dto.workOrder;

import com.foxconn.smtchangeover.enums.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkOrderResumeResponseDTO {
    private Long id;
    private String woNumber;
    private String woSapNumber;
    private String partNumber;
    private String partNumberDescription;
    private Integer quantity;
    private LocalDateTime openedAt;
    private String smtLine;
    private Integer priority;
    private Long initialPPID;
    private Long finalPPID;
    private Status status;
    private String group;
    private String userCreation;
    private LocalDateTime finalizedAt;
}