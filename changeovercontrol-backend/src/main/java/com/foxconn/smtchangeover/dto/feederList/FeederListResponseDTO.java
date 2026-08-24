package com.foxconn.smtchangeover.dto.feederList;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.FileDTO;
import com.foxconn.smtchangeover.dto.bom.BomResponseDTO;
import com.foxconn.smtchangeover.enums.FeederListStatus;
import com.foxconn.smtchangeover.model.FeederList;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeederListResponseDTO {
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

    @JsonProperty("bomRevision")
    @Schema(description = "Revisão da BOM", example = "bom-001")
    private String bomRevision;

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

    @JsonProperty("bom")
    @Schema(description = "Dados da BOM associada")
    private BomResponseDTO bomResponseDTO;

    @JsonProperty("creationDate")
    @Schema(description = "Data de carregamento do Feeder List no Sistema", example = "2025-11-27 09:58:47")
    private LocalDateTime feederListUploadedAt;

    public static FeederListResponseDTO fromEntity(FeederList feederList) {
        if (feederList == null) {
            return null;
        }

        return FeederListResponseDTO.builder()
                .id(feederList.getId())
                .partNumber(feederList.getPartNumber())
                .pcbRevision(feederList.getPcbRevision())
                .feederListRevision(feederList.getFeederListRevision())
                .bomResponseDTO(BomResponseDTO.fromEntity(feederList.getBom()))
                .bomRevision(feederList.getBom().getBomRevision())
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