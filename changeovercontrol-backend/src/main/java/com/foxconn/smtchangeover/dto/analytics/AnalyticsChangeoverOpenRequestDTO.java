package com.foxconn.smtchangeover.dto.analytics;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AnalyticsChangeoverOpenRequestDTO {

    @JsonProperty("part_number")
    private String partNumber;

    @JsonProperty("linha_id")
    private String linhaId;

    @JsonProperty("tipo_linha")
    private String tipoLinha;

    @JsonProperty("operador_id")
    private String operadorId;
}
