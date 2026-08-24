package com.foxconn.smtchangeover.dto.feederList;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.annotations.AuditField;
import com.foxconn.smtchangeover.enums.AuditFieldType;
import com.foxconn.smtchangeover.model.FeederList;
import com.foxconn.smtchangeover.model.User;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeederListRequestDTO {

    @JsonProperty("partNumber")
    @Schema(description = "Número da peça", example = "PART-12345")
    private String partNumber;

    @JsonProperty("boardRevision")
    @Schema(description = "Revisão da PCB", example = "REV-A")
    private String boardRevision;

    @JsonProperty("feederListRevision")
    @Schema(description = "Revisão do Feeder List", example = "FL-001")
    private String feederListRevision;

    @JsonProperty("group")
    @Schema(description = "Grupo", example = "SF")
    public String group;

//    @JsonProperty("createdBy")
//    @Schema(description = "Usuário que criou o registro", example = "Julia")
//    @AuditField(AuditFieldType.IDENTIFIER)
//    private String createdBy;

    @Schema(description = "Arquivo Excel", type = "string", format = "binary")
    private MultipartFile file;

    public FeederList toEntity() {
        return FeederList.builder()
                .partNumber(this.partNumber)
                .pcbRevision(this.boardRevision)
                .feederListRevision(this.feederListRevision)
                .group(this.group)
                .isCreatedByLastBom(true)
                .user(User.getLoggedUser().getRegistrationNumber())
                .build();
    }
}