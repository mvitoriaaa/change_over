package com.foxconn.smtchangeover.dto.workOrder;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.FileDTO;
import com.foxconn.smtchangeover.dto.bom.BomResponseDTO;
import com.foxconn.smtchangeover.enums.CheckListOperationStatus;
import com.foxconn.smtchangeover.enums.FeederListStatus;
import com.foxconn.smtchangeover.enums.Status;
import com.foxconn.smtchangeover.model.FeederList;
import com.foxconn.smtchangeover.model.WorkOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkOrderResponseDTO {

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    private static class FeederListResponse {
        @Schema(description = "ID do registro", example = "1")
        private Long id;

        @JsonProperty("partNumber")
        @Schema(description = "Número da peça", example = "part-12345")
        private String partNumber;

        @JsonProperty("plateRevision")
        @Schema(description = "Revisão da PCB", example = "rev-A")
        private String pcbRevision;

        @JsonProperty("feederListRevision")
        @Schema(description = "Revisão do Feeder List", example = "fl-001")
        private String feederListRevision;

        @JsonProperty("isCreatedByLastBom")
        @Schema(description = "Indica se foi criado com base na última BOM", example = "true")
        private Boolean isCreatedByLastBom;

        @JsonProperty("userCreation")
        @Schema(description = "Usuário que criou o registro", example = "Julia")
        private String user;

        @JsonProperty("versionFile")
        @Schema(description = "Versão do Feeder List, usado para tratamento interno do ChangeOverControl", example = "version-0001")
        private String version;

        @JsonProperty("group")
        @Schema(description = "Grupo", example = "SF")
        private String group;

        @JsonProperty("feederListStatus")
        @Schema(description = "Status do Feeder List no Sistema", example = "COMPLETED")
        private FeederListStatus feederListStatus;

        @JsonProperty("feederListImport")
        @Schema(description = "Dados da importação do arquivo")
        private FileDTO file;

        @JsonProperty("bomId")
        @Schema(description = "Dados da BOM associada")
        private Long bomId;

        @JsonProperty("creationDate")
        @Schema(description = "Data de carregamento do Feeder List no Sistema", example = "2025-11-27 09:58:47")
        private LocalDateTime feederListUploadedAt;

        public static FeederListResponse fromEntity(FeederList feederList) {
            if (feederList == null) {
                return null;
            }

            return FeederListResponse.builder()
                    .id(feederList.getId())
                    .partNumber(feederList.getPartNumber())
                    .pcbRevision(feederList.getPcbRevision())
                    .feederListRevision(feederList.getFeederListRevision())
                    .bomId(feederList.getBom().getId())
                    .isCreatedByLastBom(feederList.getIsCreatedByLastBom())
                    .user(feederList.getUser())
                    .version(feederList.getVersion())
                    .group(feederList.getGroup())
                    .file(FileDTO.fromEntity(feederList.getFile()))
                    .feederListUploadedAt(feederList.getUploadedAt())
                    .feederListStatus(feederList.getStatus())
                    .build();
        }
    }

    @JsonProperty("id")
    @Schema(description = "ID do registro", example = "1")
    private Long id;

    @JsonProperty("woNumber")
    private String woNumber;

    @JsonProperty("woSapNumber")
    @Schema(description = "Número da Work Order no SAP", example = "woSAP-001")
    private String woSapNumber;

    @JsonProperty("partNumber")
    @Schema(description = "Número da peça", example = "part-12345")
    private String partNumber;

    @JsonProperty("partNumberDescription")
    @Schema(description = "Descrição do da peça", example = "Placa Mãe Desktop")
    private String partNumberDescription;

    @JsonProperty("quantity")
    private Integer quantity;

    @JsonProperty("openedAt")
    private LocalDateTime openedAt;

    @JsonProperty("smtLine")
    private String smtLine;

    @JsonProperty("priority")
    private Integer priority;

    @JsonProperty("initialPpid")
    private Long initialPPID;

    @JsonProperty("finalPpid")
    private Long finalPPID;

    @Enumerated(EnumType.STRING)
    @JsonProperty("workOrderStatus")
    @Schema(description = "Status da Work Order", example = "IN_PROGRESS")
    private Status status;

    @JsonProperty("groups")
    @Schema(description = "Grupo", example = "SF")
    private String group;

    @JsonProperty("userCreation")
    @Schema(description = "Data de carregamento da Work Order no Sistema", example = "2025-11-27 09:58:47")
    private String userCreation;

    @JsonProperty("finalizedAt")
    @Schema(description = "Data de finalização do Change Over para a Work Order no Sistema", example = "2025-11-28 09:58:47")
    private LocalDateTime finalizedAt;

    @JsonProperty("bom")
    private BomResponseDTO bom;

    @JsonProperty("feederList")
    private FeederListResponse feederList;

    @JsonProperty("checklistOperationStatus")
    @Schema(description = "Status da operação de checklist vinculada a esta W.O", example = "IN_EXECUTION")
    private CheckListOperationStatus checklistOperationStatus;

    public static WorkOrderResponseDTO fromEntity(WorkOrder workOrder) {
        BomResponseDTO bomDto = null;
        FeederListResponse feederListResponse = null;

        if (workOrder == null) {
            return null;
        }

        if (workOrder.getBom() != null) {
            bomDto = BomResponseDTO.fromEntity(workOrder.getBom());
        }

        if (workOrder.getFeederList() != null) {
            feederListResponse = FeederListResponse.fromEntity(workOrder.getFeederList());
        }

        return WorkOrderResponseDTO.builder()
                .id(workOrder.getId())
                .woNumber(workOrder.getWoNumber())
                .woSapNumber(workOrder.getWoSapNumber())
                .partNumber(workOrder.getPartNumber())
                .partNumberDescription(workOrder.getPartNumberDescription())
                .smtLine(workOrder.getSmtLine())
                .group(workOrder.getGroup())
                .priority(workOrder.getPriority())
                .quantity(workOrder.getQuantity())
                .initialPPID(workOrder.getInitialPPID())
                .finalPPID(workOrder.getFinalPPID())
                .status(workOrder.getStatus())
                .userCreation(workOrder.getUserCreation())
                .openedAt(workOrder.getOpenedAt())
                .finalizedAt(workOrder.getFinalizedAt())
                .bom(bomDto)
                .feederList(feederListResponse)
                .checklistOperationStatus(
                        workOrder.getChecklistOperation() != null
                                ? workOrder.getChecklistOperation().getStatus()
                                : null
                )
                .build();
    }
}