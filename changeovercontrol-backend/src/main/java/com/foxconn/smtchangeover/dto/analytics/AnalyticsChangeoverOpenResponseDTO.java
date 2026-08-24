package com.foxconn.smtchangeover.dto.analytics;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * Shape do corpo de resposta ainda não confirmado com o time de Analytics — assume-se que o
 * changeover_id é retornado sob a chave "changeover_id" (mesma usada como referência em
 * checklist_analysis) ou, alternativamente, "id". Ajustar assim que a resposta real for validada.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnalyticsChangeoverOpenResponseDTO {

    @JsonProperty("changeover_id")
    @JsonAlias("id")
    private Long changeoverId;
}
