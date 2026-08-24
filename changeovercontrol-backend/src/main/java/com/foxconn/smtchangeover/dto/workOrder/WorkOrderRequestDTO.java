package com.foxconn.smtchangeover.dto.workOrder;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.annotations.AuditField;
import com.foxconn.smtchangeover.enums.AuditFieldType;
import com.foxconn.smtchangeover.model.WorkOrder;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkOrderRequestDTO {
    @JsonProperty("externalId")
    private Long externalIdWorkOrder;

    @JsonProperty("woNumber")
    private String woNumber;

    @JsonProperty("woSapNumber")
    @NotBlank(message = "Work Order SAP number is required")
    private String woSapNumber;

    @JsonProperty("partNumber")
    @NotBlank(message = "Part Number is required")
    private String partNumber;

    @JsonProperty("partNumberDescription")
    @NotBlank(message = "Description Part Number is required")
    private String partNumberDescription;

    @JsonProperty("smtLine")
    @NotBlank(message = "SMT Line is required")
    private String smtLine;

    @JsonProperty("quantity")
    @Positive(message = "Quantity must be positive value")
    private Integer quantity;

    @JsonProperty("group")
    private String group;

    @AuditField(AuditFieldType.IDENTIFIER)
    @JsonProperty("userCreation")
    private String userCreation;

    @JsonProperty("openedAt")
    private LocalDateTime openedAt;

    public WorkOrder toEntity() {
        return WorkOrder.builder()
                .externalIdWorkOrder(this.getExternalIdWorkOrder())
                .woNumber(this.woNumber)
                .woSapNumber(this.woSapNumber)
                .partNumber(this.partNumber)
                .partNumberDescription(this.partNumberDescription)
                .smtLine(this.smtLine)
                .quantity(this.quantity)
                .group(this.group)
                .userCreation(this.userCreation)
                .openedAt(this.openedAt)
                .build();
    }
}