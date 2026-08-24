package com.foxconn.smtchangeover.dto.checklistOccurrence;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChecklistOccurrenceResponseDTO {

    private Long id;
    private Long checklistOperationResultId;
    private Long externalId;
    private boolean technique;
    private String occurrence;
    private String solution;
    private boolean feedback;
    private String iaSolution;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
    private String operatorName;

    private Long checklistOperationId;
    private String checklistItemDescription;
    private String postName;
    private String departmentName;
    private String woSapNumber;
    private String smtLine;
    private String partNumber;
}
