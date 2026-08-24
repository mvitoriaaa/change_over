package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.analytics.AnalyticsChangeoverOpenRequestDTO;
import com.foxconn.smtchangeover.dto.analytics.AnalyticsChangeoverOpenResponseDTO;
import com.foxconn.smtchangeover.dto.analytics.AnalyticsOccurrenceRequestDTO;
import com.foxconn.smtchangeover.dto.analytics.AnalyticsOccurrenceResponseDTO;
import com.foxconn.smtchangeover.dto.checklistOccurrence.ChecklistOccurrenceRequestDTO;
import com.foxconn.smtchangeover.model.ChecklistOperationResult;
import com.foxconn.smtchangeover.model.ChecklistOperationResultOperator;
import com.foxconn.smtchangeover.repository.ChecklistOccurrenceRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationResultRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsApiClient {

    private static final String ANALYTICS_PATH = "/checklist_analysis/";
    private static final String CHANGEOVERS_PATH = "/changeovers";

    private final RestTemplate restTemplate;
    private final ChecklistOccurrenceRepository checklistOccurrenceRepository;
    private final ChecklistOperationResultRepository checklistOperationResultRepository;

    @Value("${analytics.api.url:}")
    private String analyticsApiUrl;

    @Value("${analytics.api.key:}")
    private String analyticsApiKey;

    private HttpEntity<Object> buildEntity(Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (analyticsApiKey != null && !analyticsApiKey.isBlank()) {
            headers.set("x-api-key", analyticsApiKey);
        }
        return new HttpEntity<>(body, headers);
    }

    @Async
    @Transactional
    public void callAndUpdateOccurrence(Long occurrenceId, ChecklistOccurrenceRequestDTO dto) {
        if (analyticsApiUrl == null || analyticsApiUrl.isBlank()) {
            log.info("Analytics API URL not configured. Skipping call for occurrence {}", occurrenceId);
            return;
        }

        try {
            ChecklistOperationResult result = checklistOperationResultRepository
                    .findById(dto.getChecklistOperationResultId())
                    .orElse(null);

            if (result == null) {
                log.warn("ChecklistOperationResult not found for ID {}. Skipping analytics call.", dto.getChecklistOperationResultId());
                return;
            }

            String operadorId = result.getOperators().stream()
                    .filter(op -> "RESPONSE".equals(op.getAction()))
                    .findFirst()
                    .map(ChecklistOperationResultOperator::getOperatorId)
                    .orElse(null);

            // A Analytics API exige um inteiro válido para tempo_real; quando o item ainda não
            // foi finalizado (endTime nulo), usa-se o tempo decorrido até o momento do report.
            Long tempoReal = 0L;
            if (result.getStartTime() != null) {
                LocalDateTime end = result.getEndTime() != null ? result.getEndTime() : LocalDateTime.now();
                tempoReal = Duration.between(result.getStartTime(), end).toMinutes();
            }

            var checklistOperation = result.getChecklistOperation();
            var checklistItem = result.getChecklistItem();
            var workOrder = checklistOperation.getWorkOrder();

            AnalyticsOccurrenceRequestDTO request = AnalyticsOccurrenceRequestDTO.builder()
                    .changeoverId(checklistOperation.getAnalyticsChangeoverId())
                    .problemaTex(dto.getOccurrence())
                    .solucaoTexto(dto.getSolution())
                    .ocorrenciaTecnica(dto.getTechnique())
                    .partNumber(checklistOperation.getPartNumber())
                    .linhaId(checklistOperation.getSmtLine())
                    .tipoLinha(checklistOperation.getType() != null ? checklistOperation.getType().name().toLowerCase() : null)
                    .postoProcesso(checklistItem.getPost() != null ? checklistItem.getPost().getName() : null)
                    .areaResponsavel(checklistItem.getDepartment() != null ? checklistItem.getDepartment().getName() : null)
                    .atividadeDescricao(checklistItem.getDescription())
                    .operadorId(operadorId)
                    .tempoEstimado(toMinutes(checklistItem.getActivityTime()))
                    .tempoReal(tempoReal)
                    .prioridade(toAnalyticsPriority(workOrder != null ? workOrder.getPriority() : null))
                    .build();

            AnalyticsOccurrenceResponseDTO response = restTemplate.postForObject(
                    analyticsApiUrl + ANALYTICS_PATH,
                    buildEntity(request),
                    AnalyticsOccurrenceResponseDTO.class
            );

            if (response != null && response.getIaSolution() != null) {
                checklistOccurrenceRepository.findById(occurrenceId).ifPresent(entity -> {
                    entity.setIaSolution(response.getIaSolution());
                    checklistOccurrenceRepository.save(entity);
                });
            }
        } catch (Exception e) {
            log.warn("Analytics API call failed for occurrence {}: {}", occurrenceId, e.getMessage());
        }
    }

    /**
     * Abre um changeover na Analytics API e retorna o changeover_id retornado por ela,
     * usado posteriormente para vincular as ocorrências (changeover_id) e o fechamento.
     * Chamada síncrona (não @Async), pois quem chamar precisa do id imediatamente.
     */
    public Long openChangeover(String partNumber, String linhaId, String tipoLinha, String operadorId) {
        if (analyticsApiUrl == null || analyticsApiUrl.isBlank()) {
            log.info("Analytics API URL not configured. Skipping changeover open call.");
            return null;
        }

        try {
            AnalyticsChangeoverOpenRequestDTO request = AnalyticsChangeoverOpenRequestDTO.builder()
                    .partNumber(partNumber)
                    .linhaId(linhaId)
                    .tipoLinha(tipoLinha)
                    .operadorId(operadorId)
                    .build();

            AnalyticsChangeoverOpenResponseDTO response = restTemplate.postForObject(
                    analyticsApiUrl + CHANGEOVERS_PATH + "/",
                    buildEntity(request),
                    AnalyticsChangeoverOpenResponseDTO.class
            );

            return response != null ? response.getChangeoverId() : null;
        } catch (Exception e) {
            log.warn("Analytics API call failed while opening changeover for part {}: {}", partNumber, e.getMessage());
            return null;
        }
    }

    /**
     * Fecha um changeover previamente aberto na Analytics API. Assíncrono e fire-and-forget:
     * não bloqueia a resposta de quem finaliza o checklist, e falhas são apenas logadas, sem
     * impactar o fechamento da WO/checklist no ChangeOver Control.
     */
    @Async
    public void closeChangeover(Long changeoverId) {
        if (analyticsApiUrl == null || analyticsApiUrl.isBlank() || changeoverId == null) {
            log.info("Analytics API URL not configured or changeover id missing. Skipping changeover close call.");
            return;
        }

        try {
            restTemplate.patchForObject(
                    analyticsApiUrl + CHANGEOVERS_PATH + "/" + changeoverId + "/fechar",
                    buildEntity(null),
                    Void.class
            );
        } catch (Exception e) {
            log.warn("Analytics API call failed while closing changeover {}: {}", changeoverId, e.getMessage());
        }
    }

    private Long toMinutes(LocalTime time) {
        if (time == null) return null;
        return time.getHour() * 60L + time.getMinute();
    }

    /**
     * No ChangeOver Control a prioridade da WorkOrder vai de 0 (mais baixa) a 9; a Analytics API
     * exige um inteiro >= 1. A prioridade 0 é mapeada para 1 (piso), preservando a ordem relativa
     * das demais. Nula é enviada como 1 também, já que o campo é obrigatório do lado da Analytics.
     */
    private Integer toAnalyticsPriority(Integer priority) {
        if (priority == null) return 1;
        return Math.max(priority, 1);
    }
}
