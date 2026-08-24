package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import com.foxconn.smtchangeover.model.Checklist;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ItensChecklistSummaryResponseDTO {

    private Long id;

    @JsonProperty("templateName")
    private String templateName;

    @JsonProperty("isDefaultTemplate")
    private Boolean isDefaultTemplate;

    @JsonProperty("status")
    private ChecklistAprovStatus status;

    @JsonProperty("createdBy")
    private String createdBy;

    @JsonProperty("uploadedAt")
    private LocalDateTime uploadedAt;

    @JsonProperty("totalTime")
    private LocalTime totalTime;

    @JsonProperty("duplicate")
    private Boolean duplicate;

    @JsonProperty("enable")
    private boolean enable;

    @JsonProperty("observation")
    private String observation;

    @JsonProperty("savedAt")
    private LocalDateTime savedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApprovalFlowSummary {
        private Long id;
        private String title;
        private String createdBy;
    }

    private ApprovalFlowSummary approvalFlows;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item {
        private Long id;
        private String description;
        private Long position;
        private LocalTime activityTime;
        private String postName;
        private String departmentName;
    }

    private List<Item> itens;

    public static ItensChecklistSummaryResponseDTO fromEntity(Checklist checklist) {
        return ItensChecklistSummaryResponseDTO.builder()
                .id(checklist.getId())
                .templateName(checklist.getTemplateName())
                .isDefaultTemplate(checklist.getIsDefaultTemplate())
                .status(checklist.getStatus())
                .createdBy(checklist.getCreatedBy())
                .uploadedAt(checklist.getUpdatedAt())
                .totalTime(checklist.getTotalTime())
                .enable(checklist.isEnable())
                .observation(checklist.getObservation())
                .savedAt(checklist.getUpdatedAt())
                .build();
    }
}