package com.foxconn.smtchangeover.dto.checklistOccurrence;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChecklistOccurrenceRequestDTO {

    @NotNull
    private Long checklistOperationResultId;

    private Long externalId;

    @NotNull(message = "Technique is required")
    private Boolean technique;

    @NotNull
    @Size(min = 10, message = "Occurrence must be at least 10 characters")
    private String occurrence;

    private String solution;

    private Boolean feedback;

    private String iaSolution;
}
