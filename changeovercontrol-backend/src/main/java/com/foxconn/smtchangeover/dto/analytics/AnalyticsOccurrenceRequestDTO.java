package com.foxconn.smtchangeover.dto.analytics;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AnalyticsOccurrenceRequestDTO {

    @JsonProperty("changeover_id")
    private Long changeoverId;

    @JsonProperty("problema_texto")
    private String problemaTex;

    @JsonProperty("solucao_texto")
    private String solucaoTexto;

    @JsonProperty("ocorrencia_tecnica")
    private Boolean ocorrenciaTecnica;

    @JsonProperty("part_number")
    private String partNumber;

    @JsonProperty("linha_id")
    private String linhaId;

    @JsonProperty("tipo_linha")
    private String tipoLinha;

    @JsonProperty("posto_processo")
    private String postoProcesso;

    @JsonProperty("area_responsavel")
    private String areaResponsavel;

    @JsonProperty("atividade_descricao")
    private String atividadeDescricao;

    @JsonProperty("operador_id")
    private String operadorId;

    @JsonProperty("tempo_estimado")
    private Long tempoEstimado;

    @JsonProperty("tempo_real")
    private Long tempoReal;

    @JsonProperty("prioridade")
    private Integer prioridade;
}
