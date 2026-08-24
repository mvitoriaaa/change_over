package com.foxconn.smtchangeover.dto.bom;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.annotations.AuditField;
import com.foxconn.smtchangeover.enums.AuditFieldType;
import com.foxconn.smtchangeover.model.Bom;
import com.foxconn.smtchangeover.utils.ValidateFields;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Optional;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class BomCreationRequestDTO {

    @JsonProperty("externalIdBom")
    private Long externalIdBom;

    @JsonProperty("partNumber")
    @NotBlank(message = "Part Number é obrigatório")
    private String partNumber;

    @JsonProperty("boardRevision")
    private String boardRevision;

    @JsonProperty("bomRevision")
    private String bomRevision;

    @JsonProperty("createUser")
    @NotBlank(message = "Usuário de criação é obrigatório")
    @AuditField(AuditFieldType.IDENTIFIER)
    private String createUser;

    @JsonProperty("groups")
    private String groups;

    @JsonProperty("uploadedAt")
    private LocalDateTime uploadedAt;

    @Schema(description = "Arquivo Excel", type = "string", format = "binary")
    private Optional<MultipartFile> file;

    public Bom toEntity() {
        return Bom.builder()
                .externalIdBom(this.externalIdBom)
                .partNumber(this.partNumber)
                .boardRevision(this.boardRevision)
                .bomRevision(this.bomRevision)
                .groups(this.groups)
                .createUser(this.createUser)
                .lastModifiedBy(this.createUser)
                .uploadedAt(this.uploadedAt != null ? this.uploadedAt : LocalDateTime.now())
                .lastModifiedAt(LocalDateTime.now())
                .build();
    }

    public boolean hasFile() {
        return this.file != null
                && this.file.isPresent()
                && this.file.get() != null
                && !this.file.get().isEmpty();
    }

    public void validate(String... ignore) throws IllegalAccessException {
        ValidateFields.validate(this, ignore);
    }
}