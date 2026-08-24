package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.alert.ChecklistAlertTemplateFactory;
import com.foxconn.smtchangeover.alert.ChecklistAlertTemplates;
import com.foxconn.smtchangeover.alert.channel.AlertDispatchChannel;
import com.foxconn.smtchangeover.alert.channel.AlertPayload;
import com.foxconn.smtchangeover.controller.WebsocketController;
import com.foxconn.smtchangeover.dto.checklist.ChecklistOperationResultEscalationDTO;
import com.foxconn.smtchangeover.enums.ChecklistAlertQueueStatus;
import com.foxconn.smtchangeover.enums.ChecklistAlertSendStatus;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.ChecklistAlertQueueRepository;
import com.foxconn.smtchangeover.repository.ChecklistAlertSendLogRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationResultRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Orquestra o ciclo completo de alertas para itens de checklist em atraso.
 *
 * Detecção (1 min): busca todas as operações IN_EXECUTION e localiza o flow AUTO_SCALE
 * aplicável para cada uma (match exato de partNumber > global). Se algum item está atrasado
 * e o delay máximo atingiu o threshold do nível 1, agenda nível 1 na fila.
 *
 * Despacho (30 s): processa entradas prontas, identifica o nível, resolve o nome
 * responsável por aquele nível específico, envia e agenda o próximo nível (se houver).
 * O próximo nível só é enfileirado após o disparo do nível anterior — se a operação
 * for concluída antes, processEntry descarta a entrada por ausência de itens atrasados.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChecklistAlertService {

    private static final int DAILY_SEND_LIMIT = 80;
    private static final long QUEUE_DELAY_MINUTES = 4;
    private static final long OPERATION_DELAY_THRESHOLD_MINUTES = 240; // 4h
    private static final int MIN_INTERVAL_SECONDS = 30;
    private static final int MAX_INTERVAL_SECONDS = 60;
    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");
    /** Entrada vencida há mais que este valor é descartada; nova detecção recria o ciclo. */
    private static final long MAX_STALE_HOURS = 24;
    /** Número máximo de níveis quando o flow não tem usuários cadastrados. */
    private static final int DEFAULT_MAX_LEVELS = 3;
    /**
     * Ordem dos níveis de escalada por responsibility. Cada responsibility forma um nível
     * independente — múltiplos usuários com a mesma responsibility pertencem ao mesmo nível.
     * APPROVE e OBSERVER são excluídos da escalada AUTO_SCALE.
     */
    private static final List<UserResponsibility> ESCALATION_RESPONSIBILITY_ORDER = List.of(
            UserResponsibility.TECHNICIAN,
            UserResponsibility.COORDINATOR,
            UserResponsibility.MANAGER
    );

    private final ChecklistAlertQueueRepository queueRepository;
    private final ChecklistAlertSendLogRepository sendLogRepository;
    private final ChecklistOperationRepository operationRepository;
    private final ChecklistOperationResultRepository resultRepository;
    private final ChecklistAlertTemplateFactory templateFactory;
    private final List<AlertDispatchChannel> dispatchChannels;
    private final WahaMonitorSseService sseService;
    private final WahaCircuitBreakerService circuitBreaker;
    private final WahaHealthMonitorService wahaHealthMonitor;
    private final ChecklistAlertEmailService alertEmailService;
    private final WebsocketController websocketController;

    private final Random random = new Random();


    // -------------------------------------------------------------------------
    // 1. DETECÇÃO DE ATRASO
    // -------------------------------------------------------------------------

    /**
     * Para cada operação IN_EXECUTION, localiza o flow AUTO_SCALE aplicável (mesmo
     * critério do despacho) e agenda nível 1 se o delay atingiu o threshold.
     * Usar findApplicableFlow por operação garante consistência com processEntry.
     */
    @Transactional
    public void detectAndScheduleAlerts() {
        if (isDailyLimitReached()) {
            log.debug("[ChecklistAlert] Daily limit reached — skipping detection");
            return;
        }

        List<ChecklistOperation> allOperations = operationRepository.findAllInExecution();
        if (allOperations.isEmpty()) {
            log.debug("[ChecklistAlert] Nenhuma operação IN_EXECUTION no momento");
            return;
        }

        log.info("[ChecklistAlert] {} operação(ões) IN_EXECUTION para verificar", allOperations.size());

        for (ChecklistOperation op : allOperations) {
            try {
                Flow applicableFlow = findApplicableFlow(op);
                if (applicableFlow == null) {
                    log.debug("[ChecklistAlert] Nenhum flow AUTO_SCALE aplicável | operationId={}", op.getId());
                    continue;
                }
                List<List<UserRegistration>> levelGroups = getEscalationLevelGroups(applicableFlow);
                log.debug("[ChecklistAlert] Flow '{}' (id={}) | {} nível(is) | operationId={}",
                        applicableFlow.getTitle(), applicableFlow.getId(), levelGroups.size(), op.getId());
                boolean emailOnly = !Boolean.TRUE.equals(applicableFlow.getSendWhatsapp())
                        || applicableFlow.getWhatsappGroupId() == null
                        || applicableFlow.getWhatsappGroupId().isBlank();
                boolean sendEmail = Boolean.TRUE.equals(applicableFlow.getSendEmail());
                List<UserRegistration> observers = applicableFlow.getRegistration().stream()
                        .filter(r -> r.getResponsibility() == UserResponsibility.OBSERVER)
                        .collect(Collectors.toList());
                scheduleLevel1IfNeeded(op, levelGroups, emailOnly, observers, sendEmail);
            } catch (Exception e) {
                log.error("[ChecklistAlert] Erro ao verificar operação | operationId={} | error={}",
                        op.getId(), e.getMessage(), e);
            }
        }
    }

    /**
     * Agenda o nível 1 para a operação se:
     * - Existir ao menos um item atrasado.
     * - O delay máximo do item atingiu o threshold do nível 1 (delayMinutes do grupo TECHNICIAN).
     * - Não houver nenhuma entrada PENDING para a operação (ciclo de escalada não está em andamento).
     * Quando todas as entradas anteriores são SENT/SKIPPED (sem PENDING), um novo ciclo pode iniciar.
     */
    private void scheduleLevel1IfNeeded(ChecklistOperation operation, List<List<UserRegistration>> levelGroups,
                                        boolean emailOnly, List<UserRegistration> observers, boolean sendEmail) {
        if (isDailyLimitReached()) return;

        String opLabel = "operationId=" + operation.getId();

        List<ChecklistOperationResult> results = resultRepository
                .findByChecklistOperationIdWithDetails(operation.getId());

        boolean hasDelayedItem = results.stream().anyMatch(this::isItemDelayed);
        if (!hasDelayedItem) {
            log.info("[ChecklistAlert] {} | nenhum item atrasado no momento", opLabel);
            return;
        }

        int level1ThresholdMinutes = levelGroups.isEmpty() ? 0
                : getDelayMinutesForGroup(levelGroups.get(0));

        long maxDelayMinutes = getMaxItemDelayMinutes(results);
        log.info("[ChecklistAlert] {} | delay máximo={}min | threshold nível 1={}min",
                opLabel, maxDelayMinutes, level1ThresholdMinutes);

        if (maxDelayMinutes < level1ThresholdMinutes) {
            log.info("[ChecklistAlert] {} | threshold ainda não atingido — aguardando", opLabel);
            return;
        }

        boolean hasPending = queueRepository.hasPendingEntryForOperation(operation.getId());
        if (hasPending) {
            log.info("[ChecklistAlert] {} | ciclo de escalada em andamento (entrada PENDING existe) — ignorando", opLabel);
            return;
        }

        // Garante que pelo menos um item atrasado é "novo" (nunca despachado em nenhum nível
        // nesta operação). Um item que entrou mid-ciclo e foi despachado a partir do nível 2 não
        // deve reiniciar o ciclo desde o nível 1 — ele já recebeu alertas em níveis superiores.
        Set<Long> alreadyDispatchedAtAnyLevel = getAllDispatchedResultIds(operation.getId());
        List<ChecklistOperationResult> newDelayedResults = results.stream()
                .filter(this::isItemDelayed)
                .filter(r -> !alreadyDispatchedAtAnyLevel.contains(r.getId()))
                .toList();

        if (newDelayedResults.isEmpty()) {
            log.info("[ChecklistAlert] {} | todos os itens atrasados já foram despachados em algum nível — aguardando novo item atrasado", opLabel);
            return;
        }

        // Verifica se este é o primeiro ciclo de nível 1 para esta operação (ANTES de salvar a nova entrada).
        // Observadores só recebem e-mail no primeiro disparo — entradas SKIPPED de ciclos anteriores
        // não devem re-disparar o e-mail de ciência.
        boolean isFirstL1ForOperation = sendEmail && !observers.isEmpty()
                && queueRepository.findByChecklistOperationIdAndLevelAndStatus(
                        operation.getId(), 1, ChecklistAlertQueueStatus.SENT).isEmpty()
                && queueRepository.findByChecklistOperationIdAndLevelAndStatus(
                        operation.getId(), 1, ChecklistAlertQueueStatus.SKIPPED).isEmpty();

        ChecklistAlertQueue entry = ChecklistAlertQueue.builder()
                .checklistOperationId(operation.getId())
                .level(1)
                .scheduledSendAt(LocalDateTime.now(MANAUS_ZONE).plusMinutes(QUEUE_DELAY_MINUTES))
                .status(ChecklistAlertQueueStatus.PENDING)
                .build();
        queueRepository.save(entry);
        if (!emailOnly) {
            sseService.broadcastUpdate();
        }
        log.info("[ChecklistAlert] {} | nível 1 enfileirado | delay={}min | envio agendado para {}",
                opLabel, maxDelayMinutes, entry.getScheduledSendAt());

        String smtLineName = operation.getSmtLine() != null ? operation.getSmtLine() : "-";
        String partNumber = operation.getPartNumber() != null ? operation.getPartNumber() : "-";
        Long overallDelayMinutes = calculateOverallDelayMinutes(operation);
        List<ChecklistAlertEmailService.ItemForEmail> itemsForEmail = buildItemsForEmail(newDelayedResults);

        if (sendEmail && !levelGroups.isEmpty()) {
            try {
                alertEmailService.sendLevelAlertEmails(
                        levelGroups.get(0), itemsForEmail, 1,
                        smtLineName, partNumber, overallDelayMinutes);
            } catch (Exception e) {
                log.error("[ChecklistAlert] {} | Erro ao enviar e-mails de nível 1 | error={}", opLabel, e.getMessage(), e);
            }
        }

        if (isFirstL1ForOperation) {
            try {
                alertEmailService.sendLevelAlertEmails(
                        observers, itemsForEmail, 1,
                        smtLineName, partNumber, overallDelayMinutes);
                log.info("[ChecklistAlert] {} | E-mails de observadores enviados (primeiro ciclo) | count={}", opLabel, observers.size());
            } catch (Exception e) {
                log.error("[ChecklistAlert] {} | Erro ao enviar e-mails para observadores | error={}", opLabel, e.getMessage(), e);
            }
        }

        String resultIdsCsv = newDelayedResults.stream()
                .map(r -> String.valueOf(r.getId()))
                .collect(Collectors.joining(","));
        entry.setDispatchedResultIds(resultIdsCsv);
        queueRepository.save(entry);
        List<Long> escalatedIds = newDelayedResults.stream().map(ChecklistOperationResult::getId).collect(Collectors.toList());
        websocketController.checklistOperationResultEscalatedNotification(
                new ChecklistOperationResultEscalationDTO(operation.getId(), escalatedIds));
        log.info("[ChecklistAlert] {} | escalada nível 1 notificada via WebSocket | itens={}", opLabel, escalatedIds);
    }

    // -------------------------------------------------------------------------
    // 2. DESPACHO DA FILA
    // -------------------------------------------------------------------------

    @Transactional
    public void processDueAlerts() {
        List<ChecklistAlertQueue> dueEntries = queueRepository.findDueEntries(LocalDateTime.now(MANAUS_ZONE));

        for (ChecklistAlertQueue entry : dueEntries) {
            try {
                processEntry(entry);
            } catch (Exception e) {
                log.error("[ChecklistAlert] Error processing queue entry id={} | error={}",
                        entry.getId(), e.getMessage(), e);
            }
        }
    }

    @Transactional
    protected void processEntry(ChecklistAlertQueue entry) {
        log.info("[ChecklistAlert] Processando entrada | queueId={} | operationId={} | nível={}",
                entry.getId(), entry.getChecklistOperationId(), entry.getLevel());

        // Defesa: entrada pode ter sido processada por outra instância ou transação concorrente
        if (entry.getStatus() != ChecklistAlertQueueStatus.PENDING) {
            log.warn("[ChecklistAlert] Entrada com status={} (esperado PENDING) — ignorando | queueId={}",
                    entry.getStatus(), entry.getId());
            return;
        }

        if (isDailyLimitReached()) {
            sendLogRepository.save(buildSkippedLog(entry.getChecklistOperationId(), "Limite diário atingido"));
            markSkipped(entry);
            log.info("[ChecklistAlert] SKIPPED — limite diário atingido | queueId={}", entry.getId());
            return;
        }

        if (!canSendNow()) {
            log.info("[ChecklistAlert] Aguardando intervalo mínimo entre envios | queueId={}", entry.getId());
            return;
        }

        long staleHours = ChronoUnit.HOURS.between(entry.getScheduledSendAt(), LocalDateTime.now(MANAUS_ZONE));
        if (staleHours > MAX_STALE_HOURS) {
            sendLogRepository.save(buildSkippedLog(entry.getChecklistOperationId(),
                    "Entrada obsoleta (" + staleHours + "h após agendamento)"));
            markSkipped(entry);
            log.warn("[ChecklistAlert] SKIPPED — entrada obsoleta ({}h após agendamento) | queueId={} | scheduledSendAt={} | " +
                    "Nova detecção irá recriar o ciclo se os itens ainda estiverem atrasados.",
                    staleHours, entry.getId(), entry.getScheduledSendAt());
            return;
        }

        Long operationId = entry.getChecklistOperationId();
        int currentLevel = entry.getLevel() != null ? entry.getLevel() : 1;
        List<ChecklistOperationResult> results = resultRepository.findByChecklistOperationIdWithDetails(operationId);

        // Para o nível 1: exclui qualquer item já despachado em QUALQUER nível (incluindo itens que
        // entraram mid-ciclo e foram despachados nos níveis 2/3 sem passar pelo 1). Impede que um
        // item receba o alerta de nível 1 depois de já ter recebido alertas de níveis superiores.
        // Para níveis 2+: exclui apenas itens já despachados neste nível específico, permitindo
        // que os itens que passaram pelo nível anterior avancem normalmente.
        Set<Long> alreadyDispatchedAtLevel = (currentLevel == 1)
                ? getAllDispatchedResultIds(operationId)
                : getDispatchedResultIdsForLevel(operationId, currentLevel);
        List<ChecklistOperationResult> newDelayedResults = results.stream()
                .filter(this::isItemDelayed)
                .filter(r -> !alreadyDispatchedAtLevel.contains(r.getId()))
                .toList();

        if (newDelayedResults.isEmpty()) {
            sendLogRepository.save(buildSkippedLog(operationId, "Nenhum item atrasado novo no nível " + currentLevel));
            markSkipped(entry);
            log.info("[ChecklistAlert] SKIPPED — nenhum item atrasado novo neste nível | queueId={} | level={} | operationId={}",
                    entry.getId(), currentLevel, operationId);
            return;
        }

        // Posições ordinais (1-based) dos novos itens atrasados na ordem do checklist
        Set<Long> newResultIds = newDelayedResults.stream()
                .map(ChecklistOperationResult::getId).collect(Collectors.toSet());
        List<Integer> delayedRanks = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            if (newResultIds.contains(results.get(i).getId())) {
                delayedRanks.add(i + 1);
            }
        }

        log.info("[ChecklistAlert] Itens novos atrasados (nível {}): {} | operationId={}", currentLevel, delayedRanks, operationId);

        ChecklistOperation operation = operationRepository.findById(operationId).orElse(null);
        if (operation == null) {
            sendLogRepository.save(buildSkippedLog(operationId, "Operação não encontrada"));
            markSkipped(entry);
            log.warn("[ChecklistAlert] SKIPPED — operação não encontrada | operationId={}", operationId);
            return;
        }

        Flow flow = findApplicableFlow(operation);
        if (flow == null) {
            log.warn("[ChecklistAlert] Nenhum flow AUTO_SCALE aplicável encontrado | operationId={}", operationId);
        } else {
            log.info("[ChecklistAlert] Flow aplicável: '{}' (id={}) | groupId={}", flow.getTitle(), flow.getId(), flow.getWhatsappGroupId());
        }

        List<List<UserRegistration>> levelGroups = flow != null ? getEscalationLevelGroups(flow) : List.of();

        String groupId = flow != null ? flow.getWhatsappGroupId() : null;
        Long flowId = flow != null ? flow.getId() : null;

        // Resolve os nomes de todos os responsáveis no nível do despacho atual.
        // Nível 1 → todos os TECHNICIAN do flow; nível 2 → todos os COORDINATOR; nível 3 → MANAGER.
        String responsibleNames = resolveNamesForLevel(currentLevel, levelGroups);
        log.info("[ChecklistAlert] Nível de despacho: {} | responsáveis: '{}'",
                currentLevel, responsibleNames.isBlank() ? "(sem nome)" : responsibleNames);

        // Registra os IDs despachados neste nível — inclui todos os itens novos enviados,
        // garantindo que "carregados" por outro item não reapareçam no mesmo nível.
        // Mescla com IDs já gravados na fase de detecção (email-send) para preservar itens
        // que foram concluídos entre o agendamento e o despacho WAHA.
        Set<String> allResultIds = new LinkedHashSet<>();
        String existingDispatchedIds = entry.getDispatchedResultIds();
        if (existingDispatchedIds != null && !existingDispatchedIds.isBlank()) {
            Arrays.stream(existingDispatchedIds.split(",")).map(String::trim).filter(s -> !s.isBlank()).forEach(allResultIds::add);
        }
        newDelayedResults.stream().map(r -> String.valueOf(r.getId())).forEach(allResultIds::add);
        entry.setDispatchedResultIds(String.join(",", allResultIds));

        Long overallDelayMinutes = calculateOverallDelayMinutes(operation);
        String overallDelayText = overallDelayMinutes != null ? " (" + overallDelayMinutes + "min)" : "";
        String delayedItemsText = formatDelayedItems(delayedRanks);
        String smtLineName = operation.getSmtLine() != null ? operation.getSmtLine() : "-";
        String partNumber = operation.getPartNumber() != null ? operation.getPartNumber() : "-";

        ChecklistAlertTemplates.AlertContext ctx = new ChecklistAlertTemplates.AlertContext(
                responsibleNames, smtLineName, partNumber, delayedItemsText, overallDelayText, delayedRanks.size()
        );

        ChecklistAlertTemplateFactory.TemplateResult templateResult = templateFactory.selectAndBuild(ctx);
        log.info("[ChecklistAlert] Template selecionado: V{} | mensagem:\n{}", templateResult.templateNumber(), templateResult.message());

        AlertPayload payload = AlertPayload.builder()
                .checklistOperationId(operationId)
                .smtLineName(smtLineName)
                .partNumber(partNumber)
                .whatsappGroupId(groupId)
                .flowId(flowId)
                .message(templateResult.message())
                .templateNumber(templateResult.templateNumber())
                .delayedItemNumbers(delayedRanks)
                .overallDelayMinutes(overallDelayMinutes)
                .build();

        boolean flowHasWhatsapp = flow != null && Boolean.TRUE.equals(flow.getSendWhatsapp())
                && flow.getWhatsappGroupId() != null && !flow.getWhatsappGroupId().isBlank();
        boolean sendEmail = flow != null && Boolean.TRUE.equals(flow.getSendEmail());

        if (!flowHasWhatsapp) {
            log.info("[ChecklistAlert] Flow sem WhatsApp (email-only) — avançando escalada sem impacto no WAHA monitor | queueId={} | operationId={}",
                    entry.getId(), operationId);
            entry.setStatus(ChecklistAlertQueueStatus.SENT);
            queueRepository.save(entry);
            String dispatchedCsv = entry.getDispatchedResultIds();
            if (dispatchedCsv != null && !dispatchedCsv.isBlank()) {
                List<Long> escalatedResultIds = Arrays.stream(dispatchedCsv.split(","))
                        .map(s -> Long.parseLong(s.trim()))
                        .collect(Collectors.toList());
                websocketController.checklistOperationResultEscalatedNotification(
                        new ChecklistOperationResultEscalationDTO(entry.getChecklistOperationId(), escalatedResultIds));
            }
            scheduleNextLevelIfApplicable(entry, levelGroups, operation, newDelayedResults, true, sendEmail);
            return;
        }

        dispatchToChannels(payload, entry, levelGroups, operation, newDelayedResults, sendEmail);
    }

    private void dispatchToChannels(AlertPayload payload, ChecklistAlertQueue entry,
                                     List<List<UserRegistration>> levelGroups,
                                     ChecklistOperation operation,
                                     List<ChecklistOperationResult> newDelayedResults,
                                     boolean sendEmail) {
        boolean anyApplicable = false;
        boolean anyEffectiveSend = false;
        String lastSkipReason = null;

        for (AlertDispatchChannel channel : dispatchChannels) {
            if (!channel.isApplicable(payload)) continue;
            anyApplicable = true;

            enforceMinimumInterval();

            ChecklistAlertSendLog sendLog = channel.dispatch(payload);
            sendLogRepository.save(sendLog);

            if (sendLog.getStatus() == ChecklistAlertSendStatus.SENT) {
                anyEffectiveSend = true;
                circuitBreaker.onMessageSent();
                log.info("[ChecklistAlert] Sent | operationId={} | level={} | template={} | items={}",
                        payload.checklistOperationId(), entry.getLevel(),
                        payload.templateNumber(), payload.delayedItemNumbers());
            } else if (sendLog.getStatus() == ChecklistAlertSendStatus.FAILED) {
                anyEffectiveSend = true;
                log.warn("[ChecklistAlert] Failed | operationId={} | level={} | error={}",
                        payload.checklistOperationId(), entry.getLevel(), sendLog.getErrorMessage());
            } else {
                lastSkipReason = sendLog.getErrorMessage();
                log.info("[ChecklistAlert] SKIPPED pelo canal | operationId={} | level={} | motivo={}",
                        payload.checklistOperationId(), entry.getLevel(), lastSkipReason);
            }
        }

        if (!anyApplicable) {
            sendLogRepository.save(buildSkippedLogFromPayload(payload, "Nenhum canal aplicável"));
            log.warn("[ChecklistAlert] No channel applicable | operationId={}", payload.checklistOperationId());
        }

        if (!anyApplicable || !anyEffectiveSend) {
            // Fallback de e-mail durante indisponibilidade do canal WAHA.
            // Substitui o WhatsApp por e-mail individual aos responsáveis do nível,
            // marca a entrada como SENT e agenda o próximo nível normalmente.
            // FIX: só dispara quando o flow NÃO tem e-mail habilitado (sendEmail=false) — quando
            // sendEmail=true, o e-mail deste nível já foi enviado no momento do agendamento
            // (scheduleLevel1IfNeeded / scheduleNextLevelIfApplicable), então repetir aqui duplicaria
            // o envio para os mesmos destinatários.
            if (!sendEmail && wahaHealthMonitor.isDown() && !levelGroups.isEmpty()) {
                int currentLevel = entry.getLevel() != null ? entry.getLevel() : 1;
                int levelIdx = currentLevel - 1;
                if (levelIdx < levelGroups.size()) {
                    try {
                        alertEmailService.sendLevelAlertEmails(
                                levelGroups.get(levelIdx),
                                buildItemsForEmail(newDelayedResults),
                                currentLevel,
                                payload.smtLineName(),
                                payload.partNumber(),
                                payload.overallDelayMinutes());
                        log.info("[ChecklistAlert] Fallback EMAIL disparado durante indisponibilidade WAHA | operationId={} | level={}",
                                payload.checklistOperationId(), currentLevel);
                    } catch (Exception e) {
                        log.error("[ChecklistAlert] Falha no fallback EMAIL | operationId={} | error={}",
                                payload.checklistOperationId(), e.getMessage(), e);
                    }
                }
                markSent(entry);
                scheduleNextLevelIfApplicable(entry, levelGroups, operation, newDelayedResults, false, sendEmail);
            } else {
                markSkipped(entry);
                log.info("[ChecklistAlert] Entrada marcada SKIPPED — nenhum envio efetivo | queueId={} | operationId={}",
                        entry.getId(), payload.checklistOperationId());
            }
        } else {
            markSent(entry);
            scheduleNextLevelIfApplicable(entry, levelGroups, operation, newDelayedResults, false, sendEmail);
        }
    }

    // -------------------------------------------------------------------------
    // 3. NÍVEIS DE ESCALADA
    // -------------------------------------------------------------------------

    /**
     * Agrupa os membros do flow por responsibility na ordem de escalada definida por
     * ESCALATION_RESPONSIBILITY_ORDER (TECHNICIAN → COORDINATOR → MANAGER).
     * Cada grupo forma um nível de escalada independente — múltiplos membros com a mesma
     * responsibility pertencem ao mesmo nível e recebem o alerta juntos.
     * APPROVE e OBSERVER são excluídos da escalada AUTO_SCALE.
     */
    private List<List<UserRegistration>> getEscalationLevelGroups(Flow flow) {
        if (flow.getRegistration() == null || flow.getRegistration().isEmpty()) return List.of();
        Map<UserResponsibility, List<UserRegistration>> byResp = flow.getRegistration().stream()
                .filter(r -> r.getResponsibility() != UserResponsibility.OBSERVER)
                .filter(r -> r.getResponsibility() != UserResponsibility.APPROVE)
                .collect(Collectors.groupingBy(UserRegistration::getResponsibility));
        return ESCALATION_RESPONSIBILITY_ORDER.stream()
                .filter(byResp::containsKey)
                .map(resp -> byResp.get(resp).stream()
                        .filter(r -> r.getPosition() != null)
                        .sorted(Comparator.comparingInt(UserRegistration::getPosition))
                        .collect(Collectors.toList()))
                .filter(g -> !g.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * Após disparar o nível N com sucesso, agenda o nível N+1.
     * O delay do próximo nível é lido do primeiro membro do grupo de responsabilidade
     * correspondente. Quando o flow não tem usuários, usa defaults (5/10/15 min).
     * Guard contra duplicata: não cria o próximo nível se já existe PENDING para ele.
     * Chamadas de flows WhatsApp usam o overload sem emailOnly (false por padrão).
     */
    private void scheduleNextLevelIfApplicable(ChecklistAlertQueue sentEntry,
                                                List<List<UserRegistration>> levelGroups,
                                                ChecklistOperation operation,
                                                List<ChecklistOperationResult> newDelayedResults,
                                                boolean emailOnly, boolean sendEmail) {
        if (sentEntry.getLevel() == null) return;

        int nextLevel = sentEntry.getLevel() + 1;
        int maxLevels = levelGroups.isEmpty() ? DEFAULT_MAX_LEVELS : levelGroups.size();

        if (nextLevel > maxLevels) {
            log.info("[ChecklistAlert] Nível {} é o último — ciclo de escalada encerrado | operationId={}",
                    sentEntry.getLevel(), sentEntry.getChecklistOperationId());
            return;
        }

        // Previne entrada duplicada para o próximo nível
        boolean nextLevelAlreadyPending = !queueRepository
                .findByChecklistOperationIdAndLevelAndStatus(
                        sentEntry.getChecklistOperationId(), nextLevel, ChecklistAlertQueueStatus.PENDING)
                .isEmpty();
        if (nextLevelAlreadyPending) {
            log.warn("[ChecklistAlert] Entrada PENDING para nível {} já existe — não duplicar | operationId={}",
                    nextLevel, sentEntry.getChecklistOperationId());
            return;
        }

        int delayMinutes;
        if (levelGroups.isEmpty()) {
            delayMinutes = getDefaultDelayForLevel(nextLevel);
        } else {
            delayMinutes = getDelayMinutesForGroup(levelGroups.get(nextLevel - 1));
            if (delayMinutes <= 0) delayMinutes = getDefaultDelayForLevel(nextLevel);
        }

        ChecklistAlertQueue nextEntry = ChecklistAlertQueue.builder()
                .checklistOperationId(sentEntry.getChecklistOperationId())
                .level(nextLevel)
                .scheduledSendAt(LocalDateTime.now(MANAUS_ZONE).plusMinutes(delayMinutes))
                .status(ChecklistAlertQueueStatus.PENDING)
                .build();
        queueRepository.save(nextEntry);
        if (!emailOnly) {
            sseService.broadcastUpdate();
        }
        log.info("[ChecklistAlert] Próximo nível agendado | operationId={} | level={} | delay={}min | scheduledAt={}",
                sentEntry.getChecklistOperationId(), nextLevel, delayMinutes, nextEntry.getScheduledSendAt());

        int nextLevelIdx = nextLevel - 1;
        if (sendEmail && !levelGroups.isEmpty() && nextLevelIdx < levelGroups.size() && operation != null) {
            try {
                String smtLineName = operation.getSmtLine() != null ? operation.getSmtLine() : "-";
                String partNumber = operation.getPartNumber() != null ? operation.getPartNumber() : "-";
                Long overallDelayMinutes = calculateOverallDelayMinutes(operation);
                alertEmailService.sendLevelAlertEmails(
                        levelGroups.get(nextLevelIdx), buildItemsForEmail(newDelayedResults), nextLevel,
                        smtLineName, partNumber, overallDelayMinutes);
            } catch (Exception e) {
                log.error("[ChecklistAlert] Erro ao enviar e-mails de nível {} | operationId={} | error={}",
                        nextLevel, sentEntry.getChecklistOperationId(), e.getMessage(), e);
            }
        }

        String nextResultIdsCsv = newDelayedResults.stream()
                .map(r -> String.valueOf(r.getId()))
                .collect(Collectors.joining(","));
        nextEntry.setDispatchedResultIds(nextResultIdsCsv);
        queueRepository.save(nextEntry);
        List<Long> nextEscalatedIds = newDelayedResults.stream().map(ChecklistOperationResult::getId).collect(Collectors.toList());
        websocketController.checklistOperationResultEscalatedNotification(
                new ChecklistOperationResultEscalationDTO(sentEntry.getChecklistOperationId(), nextEscalatedIds));
        log.info("[ChecklistAlert] escalada nível {} notificada via WebSocket | operationId={} | itens={}",
                nextLevel, sentEntry.getChecklistOperationId(), nextEscalatedIds);
    }

    /**
     * Retorna o delayMinutes do primeiro membro do grupo (todos os membros do mesmo nível
     * tipicamente compartilham o mesmo valor). Retorna 0 se o grupo estiver vazio ou sem delay.
     */
    private int getDelayMinutesForGroup(List<UserRegistration> group) {
        if (group.isEmpty()) return 0;
        Integer delay = group.get(0).getDelayMinutes();
        return (delay != null && delay > 0) ? delay : 0;
    }

    /** Delays padrão por nível quando o flow não tem usuários configurados. */
    private int getDefaultDelayForLevel(int level) {
        return switch (level) {
            case 1 -> 5;
            case 2 -> 10;
            default -> 15;
        };
    }

    /**
     * Retorna o conjunto de ChecklistOperationResult IDs que já foram incluídos em algum
     * dispatch SENT para o nível informado nesta operação.
     */
    private Set<Long> getDispatchedResultIdsForLevel(Long operationId, int level) {
        return queueRepository
                .findByChecklistOperationIdAndLevelAndStatus(operationId, level, ChecklistAlertQueueStatus.SENT)
                .stream()
                .filter(q -> q.getDispatchedResultIds() != null && !q.getDispatchedResultIds().isBlank())
                .flatMap(q -> Arrays.stream(q.getDispatchedResultIds().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isBlank())
                        .map(Long::parseLong))
                .collect(Collectors.toSet());
    }

    /**
     * Retorna o conjunto de ChecklistOperationResult IDs já despachados em QUALQUER nível
     * para esta operação. Usado para determinar se um item é verdadeiramente novo (nunca
     * recebeu alerta) antes de iniciar um ciclo a partir do nível 1.
     * Itens que entraram mid-ciclo (despachados em L2/L3 sem passar pelo L1) estão neste
     * conjunto e não devem disparar nem receber novo alerta de nível 1.
     */
    private Set<Long> getAllDispatchedResultIds(Long operationId) {
        return queueRepository.findSentByChecklistOperationId(operationId)
                .stream()
                .filter(q -> q.getDispatchedResultIds() != null && !q.getDispatchedResultIds().isBlank())
                .flatMap(q -> Arrays.stream(q.getDispatchedResultIds().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isBlank())
                        .map(Long::parseLong))
                .collect(Collectors.toSet());
    }

    // -------------------------------------------------------------------------
    // 4. CÁLCULO DE ITENS ATRASADOS
    // -------------------------------------------------------------------------

    private List<Integer> getDelayedItemRanks(List<ChecklistOperationResult> results) {
        List<Integer> delayed = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            if (isItemDelayed(results.get(i))) {
                delayed.add(i + 1);
            }
        }
        return delayed;
    }

    private boolean isItemDelayed(ChecklistOperationResult result) {
        if (result.getStartTime() == null) return false;
        if (result.getEndTime() != null) return false;

        ChecklistItens item = result.getChecklistItem();
        if (item == null || item.getActivityTime() == null) return false;

        LocalTime activityTime = item.getActivityTime();
        Duration activityDuration = Duration.ofHours(activityTime.getHour())
                .plusMinutes(activityTime.getMinute())
                .plusSeconds(activityTime.getSecond());

        LocalDateTime deadline = result.getStartTime().plus(activityDuration);
        return LocalDateTime.now(MANAUS_ZONE).isAfter(deadline);
    }

    /** Retorna o maior delay em minutos dentre todos os itens atrasados. */
    private long getMaxItemDelayMinutes(List<ChecklistOperationResult> results) {
        return results.stream()
                .filter(this::isItemDelayed)
                .mapToLong(this::getItemDelayMinutes)
                .max()
                .orElse(0);
    }

    /** Quantos minutos um item está atrasado em relação ao seu deadline. Retorna 0 se não atrasado. */
    private long getItemDelayMinutes(ChecklistOperationResult result) {
        if (result.getStartTime() == null || result.getEndTime() != null) return 0;
        ChecklistItens item = result.getChecklistItem();
        if (item == null || item.getActivityTime() == null) return 0;
        LocalTime t = item.getActivityTime();
        Duration activityDuration = Duration.ofHours(t.getHour())
                .plusMinutes(t.getMinute()).plusSeconds(t.getSecond());
        LocalDateTime deadline = result.getStartTime().plus(activityDuration);
        return Math.max(0, Duration.between(deadline, LocalDateTime.now(MANAUS_ZONE)).toMinutes());
    }

    /**
     * Retorna os nomes de todos os responsáveis no grupo de escalada do nível informado.
     * Nível 1 → todos os TECHNICIAN; nível 2 → todos os COORDINATOR; nível 3 → todos os MANAGER.
     * Retorna "" quando o flow não possui usuários configurados ou o índice está fora do range.
     */
    private String resolveNamesForLevel(int level, List<List<UserRegistration>> levelGroups) {
        if (levelGroups.isEmpty()) return "";
        int idx = level - 1;
        if (idx < 0 || idx >= levelGroups.size()) return "";
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (UserRegistration reg : levelGroups.get(idx)) {
            if (reg.getUser() == null || reg.getUser().getEmployee() == null) continue;
            String name = reg.getUser().getEmployee().getFullName();
            if (name != null && !name.isBlank()) names.add(name);
        }
        return String.join(", ", names);
    }

    // -------------------------------------------------------------------------
    // 5. FLOW DE ESCALADA APLICÁVEL
    // -------------------------------------------------------------------------

    /**
     * Retorna o flow AUTO_SCALE diretamente vinculado à operação via FK.
     * Retorna null se não há flow atribuído, se está desabilitado ou sem canal ativo.
     */
    private Flow findApplicableFlow(ChecklistOperation operation) {
        Flow flow = operation.getFlow();
        if (flow == null) return null;
        if (!Boolean.TRUE.equals(flow.getEnabled())) return null;
        if (!Boolean.TRUE.equals(flow.getSendEmail()) &&
            !(Boolean.TRUE.equals(flow.getSendWhatsapp()) &&
              flow.getWhatsappGroupId() != null && !flow.getWhatsappGroupId().isBlank())) {
            return null;
        }
        return flow;
    }

    // -------------------------------------------------------------------------
    // 6. LIMITES E INTERVALOS
    // -------------------------------------------------------------------------

    private boolean isDailyLimitReached() {
        LocalDate today = LocalDate.now(MANAUS_ZONE);
        long count = sendLogRepository.countDailySends(
                today.atStartOfDay(MANAUS_ZONE).toLocalDateTime(),
                today.plusDays(1).atStartOfDay(MANAUS_ZONE).toLocalDateTime());
        return count >= DAILY_SEND_LIMIT;
    }

    private boolean canSendNow() {
        List<ChecklistAlertSendLog> lastSentList = sendLogRepository
                .findLastSent(org.springframework.data.domain.PageRequest.of(0, 1));
        if (lastSentList.isEmpty()) return true;

        LocalDateTime lastSentAt = lastSentList.get(0).getSentAt();
        if (lastSentAt == null) return true;

        long secondsSinceLast = Duration.between(lastSentAt, LocalDateTime.now(MANAUS_ZONE)).toSeconds();
        if (secondsSinceLast < 0) return true; // sentAt no futuro (clock skew) — pode enviar
        return secondsSinceLast >= MIN_INTERVAL_SECONDS;
    }

    private void enforceMinimumInterval() {
        List<ChecklistAlertSendLog> lastSentList = sendLogRepository
                .findLastSent(org.springframework.data.domain.PageRequest.of(0, 1));

        if (lastSentList.isEmpty() || lastSentList.get(0).getSentAt() == null) return;

        long secondsSinceLast = Duration.between(lastSentList.get(0).getSentAt(), LocalDateTime.now(MANAUS_ZONE)).toSeconds();
        if (secondsSinceLast < 0) {
            // sentAt is ahead of the server clock (clock skew) — proceed immediately
            log.debug("[ChecklistAlert] sentAt no futuro ({}s) — skipping minimum interval wait", secondsSinceLast);
            return;
        }

        int targetInterval = MIN_INTERVAL_SECONDS + random.nextInt(MAX_INTERVAL_SECONDS - MIN_INTERVAL_SECONDS + 1);
        if (secondsSinceLast < targetInterval) {
            long waitMs = (targetInterval - secondsSinceLast) * 1_000L;
            log.debug("[ChecklistAlert] Aguardando {}ms antes do envio (intervalo aleatório {}s)", waitMs, targetInterval);
            try {
                Thread.sleep(waitMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    // -------------------------------------------------------------------------
    // 7. UTILITÁRIOS
    // -------------------------------------------------------------------------

    private List<ChecklistAlertEmailService.ItemForEmail> buildItemsForEmail(List<ChecklistOperationResult> results) {
        return results.stream()
                .filter(r -> r.getChecklistItem() != null)
                .sorted(Comparator.comparingLong((ChecklistOperationResult r) ->
                        r.getChecklistItem().getPosition() != null ? r.getChecklistItem().getPosition() : Long.MAX_VALUE))
                .map(r -> new ChecklistAlertEmailService.ItemForEmail(
                        r.getChecklistItem().getPosition() != null ? r.getChecklistItem().getPosition() : 0L,
                        r.getChecklistItem().getDescription() != null ? r.getChecklistItem().getDescription() : "?",
                        getItemDelayMinutes(r)))
                .toList();
    }

    private Long calculateOverallDelayMinutes(ChecklistOperation operation) {
        if (operation.getStartTime() == null) return null;
        long elapsedMinutes = Duration.between(operation.getStartTime(), LocalDateTime.now(MANAUS_ZONE)).toMinutes();
        if (elapsedMinutes <= OPERATION_DELAY_THRESHOLD_MINUTES) return null;
        return elapsedMinutes - OPERATION_DELAY_THRESHOLD_MINUTES;
    }

    private String formatDelayedItems(List<Integer> ranks) {
        if (ranks.isEmpty()) return "";
        if (ranks.size() == 1) return String.valueOf(ranks.get(0));
        if (ranks.size() == 2) return ranks.get(0) + " e " + ranks.get(1);
        List<Integer> allButLast = ranks.subList(0, ranks.size() - 1);
        String joined = allButLast.stream().map(String::valueOf).collect(Collectors.joining(", "));
        return joined + " e " + ranks.get(ranks.size() - 1);
    }

    private ChecklistAlertSendLog buildSkippedLog(Long operationId, String reason) {
        return ChecklistAlertSendLog.builder()
                .checklistOperationId(operationId)
                .status(ChecklistAlertSendStatus.SKIPPED)
                .errorMessage(reason)
                .sentAt(LocalDateTime.now(MANAUS_ZONE))
                .build();
    }

    private ChecklistAlertSendLog buildSkippedLogFromPayload(AlertPayload payload, String reason) {
        String itemNumbers = payload.delayedItemNumbers() != null
                ? payload.delayedItemNumbers().stream().map(String::valueOf).collect(Collectors.joining(", "))
                : null;
        return ChecklistAlertSendLog.builder()
                .checklistOperationId(payload.checklistOperationId())
                .smtLineName(payload.smtLineName())
                .partNumber(payload.partNumber())
                .delayedItemNumbers(itemNumbers)
                .overallDelayMinutes(payload.overallDelayMinutes())
                .whatsappGroupId(payload.whatsappGroupId())
                .flowId(payload.flowId())
                .status(ChecklistAlertSendStatus.SKIPPED)
                .errorMessage(reason)
                .sentAt(LocalDateTime.now(MANAUS_ZONE))
                .build();
    }

    private void markSent(ChecklistAlertQueue entry) {
        entry.setStatus(ChecklistAlertQueueStatus.SENT);
        queueRepository.save(entry);
        sseService.broadcastUpdate();

        String csv = entry.getDispatchedResultIds();
        if (csv != null && !csv.isBlank()) {
            List<Long> escalatedResultIds = Arrays.stream(csv.split(","))
                    .map(s -> Long.parseLong(s.trim()))
                    .collect(Collectors.toList());
            websocketController.checklistOperationResultEscalatedNotification(
                    new ChecklistOperationResultEscalationDTO(entry.getChecklistOperationId(), escalatedResultIds));
        }
    }

    private void markSkipped(ChecklistAlertQueue entry) {
        entry.setStatus(ChecklistAlertQueueStatus.SKIPPED);
        queueRepository.save(entry);
        sseService.broadcastUpdate();
    }

    // -------------------------------------------------------------------------
    // 8. DADOS PARA DASHBOARD
    // -------------------------------------------------------------------------

    public long countDailySends() {
        LocalDate today = LocalDate.now(MANAUS_ZONE);
        return sendLogRepository.countDailySends(
                today.atStartOfDay(MANAUS_ZONE).toLocalDateTime(),
                today.plusDays(1).atStartOfDay(MANAUS_ZONE).toLocalDateTime());
    }

    public long countPendingQueue() {
        return queueRepository.findDueEntries(LocalDateTime.now(MANAUS_ZONE).plusHours(24)).size();
    }
}
