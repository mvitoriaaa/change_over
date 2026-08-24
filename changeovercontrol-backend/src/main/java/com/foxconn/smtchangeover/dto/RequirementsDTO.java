package com.foxconn.smtchangeover.dto;

import com.foxconn.smtchangeover.model.Requirements;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RequirementsDTO {
    private Long id;

    private Long dependentChecklistItemId;
    private String dependentChecklistItemDescription;

    private Long requiredChecklistItemId;
    private String requiredChecklistItemDescription;

    public static RequirementsDTO fromEntity(Requirements requirement) {
        return RequirementsDTO.builder()
                .id(requirement.getId())
                .dependentChecklistItemId(requirement.getBlockedChecklistItem().getId())
                .dependentChecklistItemDescription(requirement.getBlockedChecklistItem().getDescription())
                .requiredChecklistItemId(requirement.getRequiredChecklistItem().getId())
                .requiredChecklistItemDescription(requirement.getRequiredChecklistItem().getDescription())
                .build();
    }

}