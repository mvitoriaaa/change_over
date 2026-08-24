package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import com.foxconn.smtchangeover.model.Checklist;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChecklistResponseDTO {

    @JsonProperty("id")
    private Long id;

    @JsonProperty("templateName")
    private String templateName;

    @JsonProperty("isDefaultTemplate")
    private Boolean isDefaultTemplate;

    @JsonProperty("status")
    private ChecklistAprovStatus status;

    @JsonProperty("enable")
    private Boolean enable;

    @JsonProperty("createdBy")
    private String createdBy;

    @JsonProperty("dataAbertura")
    private LocalDateTime uploadedAt;

    @JsonProperty("duplicate")
    private Boolean duplicate;

    @JsonProperty("observation")
    private String observation;

    @JsonProperty("totalTime")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime totalTime;

    public static ChecklistResponseDTO fromEntity(Checklist checklist) {
        if (checklist == null) {
            return null;
        }

        return ChecklistResponseDTO.builder()
                .id(checklist.getId())
                .templateName(checklist.getTemplateName())
                .isDefaultTemplate(checklist.getIsDefaultTemplate())
                .status(checklist.getStatus())
                .enable(checklist.isEnable())
                .createdBy(checklist.getCreatedBy())
                .uploadedAt(checklist.getCreatedAt())
                .duplicate(checklist.isDuplicate())
                .observation(checklist.getObservation())
                .totalTime(checklist.getTotalTime())
                .build();
    }
}