package com.foxconn.smtchangeover.dto.bom;

import com.foxconn.smtchangeover.model.Bom;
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
public class BomResponseDTO {
    @Schema(description = "ID do registro", example = "1")
    private Long id;

    @Schema(description = "ID externo da BOM", example = "209")
    private Long externalIdBom;

    @Schema(description = "Número da peça", example = "PART-12345")
    private String partNumber;

    @Schema(description = "Revisão da PCB", example = "REV-A")
    private String boardRevision;

    @Schema(description = "Revisão da BOM", example = "BOM-001")
    private String bomRevision;

    @Schema(description = "Grupo", example = "SF")
    private String groups;

    @Schema(description = "Versão da BOM, usado para tratamento interno do ChangeOverControl", example = "Version-0001")
    private String version;

    @Schema(description = "Nome do arquivo da BOM", example = "BOM-MAO01.xls")
    private String fileName;

    @Schema(description = "Extensão do arquivo", example = ".xls")
    private String fileExtension;

    @Schema(description = "Data de carregamento da BOM no Sistema", example = "2025-11-27 09:58:47")
    private LocalDateTime uploadedAt;

    @Schema(description = "Data de criação do registro no sistema", example = "2025-11-27 09:51:00")
    private LocalDateTime createdAt;

    @Schema(description = "Data da última modificação", example = "2025-11-27 09:58:37")
    private LocalDateTime lastModifiedAt;

    @Schema(description = "Criado por", example = "Julia")
    private String createUser;

    @Schema(description = "Modificado por", example = "Julia")
    private String lastModifiedBy;

    public static BomResponseDTO fromEntity(Bom bom) {
        if (bom == null) {
            return null;
        }

        return BomResponseDTO.builder()
                .id(bom.getId())
                .externalIdBom(bom.getExternalIdBom())
                .partNumber(bom.getPartNumber())
                .boardRevision(bom.getBoardRevision())
                .bomRevision(bom.getBomRevision())
                .groups(bom.getGroups())
                .version(bom.getVersion())
                .fileName(bom.getFileName())
                .fileExtension(bom.getFileExtension())
                .uploadedAt(bom.getUploadedAt())
                .createdAt(bom.getCreatedAt())
                .lastModifiedAt(bom.getLastModifiedAt())
                .createUser(bom.getCreateUser())
                .lastModifiedBy(bom.getLastModifiedBy())
                .build();
    }
}