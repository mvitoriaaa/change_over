package com.foxconn.smtchangeover.dto.checklist;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ChecklistItemWithRequirementsDTO {
    private Long idItem;
    private List<RequirementDTO> requirements;

    @Data
    @Builder
    public static class RequirementDTO {
        private Long idItem;
        private String description;
    }
}