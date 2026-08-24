package com.foxconn.smtchangeover.dto.wf;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.enums.WfStatus;
import com.foxconn.smtchangeover.model.Wf;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WfRequestDTO {

    @JsonProperty("woSap")
    @NotBlank(message = "Wo Sap is required")
    private String woSap;

    @JsonProperty("smtLine")
    @NotBlank(message = "SMT Line is required")
    private String smtLine;

    @JsonProperty("partNumber")
    @NotBlank(message = "Part Number is required")
    private String partNumber;

    public Wf toEntity() {
        return Wf.builder()
                .woSapFk(this.woSap)
                .status(WfStatus.IN_PROGRESS)
                .partNumber(this.partNumber)
                .smtLine(this.smtLine)
                .openedAt(LocalDateTime.now())
                .build();
    }

}