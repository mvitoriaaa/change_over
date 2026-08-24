package com.foxconn.smtchangeover.dto.checklist;

import com.foxconn.smtchangeover.dto.DepartmentDTO;
import com.foxconn.smtchangeover.dto.PostDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChecklistItensResponseDTO {
    private Long id;
    private PostDTO post;
    private DepartmentDTO department;
    private String description;
    private LocalTime activityTime;
    private String createdBy;
    private Long position;
    private List<ChecklistItensRequirementDTO> requirements;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChecklistItensRequirementDTO {
        private Long id;
        private String post;
        private String department;
        private String description;
        private Long position;
    }
}