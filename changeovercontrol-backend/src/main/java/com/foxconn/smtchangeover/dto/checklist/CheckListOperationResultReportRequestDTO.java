package com.foxconn.smtchangeover.dto.checklist;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CheckListOperationResultReportRequestDTO {
    private Long id;

    @NotBlank(message = "Report não poder vazio")
    @NotNull(message = "Report não pode ser Null")
    @Length(max = 200, message = "O report deve ter no máximo 200 caracteres")
    private String report;

    @NotBlank(message = "OperatorId não pode ser vazio")
    @NotNull(message = "OperatorId não pode null")
    String operatorId;
}
