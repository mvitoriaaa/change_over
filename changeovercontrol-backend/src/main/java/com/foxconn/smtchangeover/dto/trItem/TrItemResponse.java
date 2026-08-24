package com.foxconn.smtchangeover.dto.trItem;

import com.foxconn.smtchangeover.dto.workOrder.WorkOrderResponseDTO;
import com.foxconn.smtchangeover.enums.TrItemStatus;
import com.foxconn.smtchangeover.model.TrItem;
import io.swagger.v3.oas.annotations.media.Schema;
import jdk.jfr.Percentage;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrItemResponse {
    @Schema(description = "ID do registro", example = "1")
    private Long id;

    @Schema(description = "Número do TR", example = "tr-001")
    private String trNumber;

    private Boolean isWfGenerated;

    @Schema(description = "Status do TR", example = "IN_PROGRESS")
    private TrItemStatus status;

    @Schema(description = "Porcentagem do material separado", example = "51%")
    @Percentage
    private int percentageSeparation;

    @Schema(description = "Porcentagem do material entregue", example = "27%")
    @Percentage
    private int deliveryPercentage;

    private WorkOrderResponseDTO workOrder;

    public static TrItemResponse fromEntity(TrItem trItem) {
        if (trItem == null) {
            return null;
        }

        return TrItemResponse.builder()
                .id(trItem.getId())
                .trNumber(trItem.getTrNumber())
                .isWfGenerated(trItem.getWf() != null ? trItem.getWf().getIsCreatedByFeederList() : false)
                .workOrder(WorkOrderResponseDTO.fromEntity(trItem.getWorkOrder()))
                .status(trItem.getStatus())
                .percentageSeparation(trItem.getPercentageSeparation())
                .deliveryPercentage(trItem.getDeliveryPercentage())
                .build();
    }
}
