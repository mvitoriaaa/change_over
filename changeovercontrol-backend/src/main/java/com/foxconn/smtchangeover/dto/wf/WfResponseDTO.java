package com.foxconn.smtchangeover.dto.wf;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.enums.WfStatus;
import com.foxconn.smtchangeover.model.Wf;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WfResponseDTO {

    private Long id;

    @JsonProperty("priority")
    private Integer priority;

    @JsonProperty("woSapNumber")
    private String woSapNumber;

    @JsonProperty("partNumber")
    private String partNumber;

    @JsonProperty("group")
    private String group;

    @JsonProperty("smtLine")
    private String smtLine;

    @Enumerated(EnumType.STRING)
    @JsonProperty("wfStatus")
    private WfStatus status;

    @JsonProperty("wfVersion")
    private String wfVersion;

    @JsonProperty("feederList")
    private Boolean feederList;

    @JsonProperty("wf")
    private Boolean wf;

    @JsonProperty("bomImport")
    private LocalDateTime bomImport;

    @JsonProperty("feederImport")
    private LocalDateTime feederImport;

    @JsonProperty("openedAt")
    private LocalDateTime openedAt;


    public static WfResponseDTO fromEntity(Wf wf) {
        return WfResponseDTO.builder()
                .id(wf.getId())
                .partNumber(wf.getPartNumber())
                .status(wf.getStatus())
                .wfVersion(wf.getVersion())
                .woSapNumber(wf.getWoSapFk())
                .wf(wf.getIsCreatedByFeederList())
                .openedAt(wf.getOpenedAt())
                .build();
    }
}