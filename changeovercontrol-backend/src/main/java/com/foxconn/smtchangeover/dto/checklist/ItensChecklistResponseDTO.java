package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItensChecklistResponseDTO {

    private Long id;
    private String checklistName;
    private String postName;
    private String departmentName;
    private String description;
    private Long position;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime activityTime;
}

