package com.foxconn.smtchangeover.dto.checklist;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class ItensChecklistUpdateDTO {
    private Long id;

    private Long checklistId;

    private Long position;

    @NotNull
    private Long postId;

    @NotNull
    private Long departmentId;

    private String description;

    private LocalTime activityTime;

    private String createdBy;
}