package com.foxconn.smtchangeover.dto.wfView;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.enums.Status;
import com.foxconn.smtchangeover.model.WfUnifiedView;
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
public class WfViewResponseDTO {

    @JsonProperty("id")
    private String id;

    @JsonProperty("woSapNumber")
    private String woSapNumber;

    @JsonProperty("partNumber")
    private String partNumber;

    @Enumerated(EnumType.STRING)
    @JsonProperty("wfStatus")
    private Status status;

    @JsonProperty("smtLine")
    private String smtLine;

    @JsonProperty("openedAt")
    private LocalDateTime openedAt;

    @JsonProperty("bomImport")
    private LocalDateTime bomImport;

    @JsonProperty("feederImport")
    private LocalDateTime feederImport;

    @JsonProperty("feederList")
    private Boolean feederList;

    @JsonProperty("priority")
    private Integer priority;

    @JsonProperty("wf")
    private Boolean wf;

    @JsonProperty("group")
    private String group;

    @JsonProperty("wfVersion")
    private String wfVersion;


    public static WfViewResponseDTO fromView(WfUnifiedView wf) {
        return WfViewResponseDTO.builder()
                .id(wf.getId())
                .woSapNumber(wf.getWoSapNumber())
                .partNumber(wf.getPartNumber())
                .status(wf.getStatus())
                .smtLine(wf.getSmtLine())
                .priority(wf.getPriority())
                .group(wf.getGroupName())
                .wfVersion(wf.getVersion())
                .bomImport(wf.getBomImport())
                .feederImport(wf.getFeederImport())
                .openedAt(wf.getOpenedAt())
                .feederList(wf.getCreatedLastBom())
                .wf(wf.getCreatedLastFeeder())
                .build();
    }

}
