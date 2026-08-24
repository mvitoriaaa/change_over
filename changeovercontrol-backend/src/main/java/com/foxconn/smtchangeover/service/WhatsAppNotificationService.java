package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.WahaGroupDTO;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.Employee;
import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.records.WahaGroupResponse;
import com.foxconn.smtchangeover.repository.ChecklistRepository;
import com.foxconn.smtchangeover.repository.UserResgistrationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class WhatsAppNotificationService {

    private static final String SEND_TEXT_PATH = "/api/sendText";
    private static final String SEND_SEEN_PATH = "/api/sendSeen";
    private static final String START_TYPING_PATH = "/api/startTyping";
    private static final String STOP_TYPING_PATH = "/api/stopTyping";
    private static final String OWNER_NUMBER = "559294382030@s.whatsapp.net";
    private static final String GROUPS_PATH = "/api/default/groups";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final int TYPING_DELAY_MIN_MS = 5_000;
    private static final int TYPING_DELAY_MAX_MS = 15_000;

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String apiKey;
    private final String session;
    private final ChecklistRepository checklistRepository;
    private final UserResgistrationRepository userResgistrationRepository;

    @Value("${app.waha.enabled:true}")
    private boolean wahaEnabled;

    public WhatsAppNotificationService(RestTemplate restTemplate,
                                       @Value("${waha.base-url}") String baseUrl,
                                       @Value("${waha.api-key}") String apiKey,
                                       @Value("${waha.session}") String session,
                                       ChecklistRepository checklistRepository,
                                       UserResgistrationRepository userResgistrationRepository) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.session = session;
        this.checklistRepository = checklistRepository;
        this.userResgistrationRepository = userResgistrationRepository;
    }

    /**
     * Envia uma mensagem de texto via WhatsApp usando o WAHA.
     *
     * @param chatId ID do destinatário no formato aceito pelo WAHA (ex: "5592999999999@c.us")
     * @param text   Texto da mensagem a ser enviada
     */
    public void sendMessage(String chatId, String text) {
        String url = baseUrl + SEND_TEXT_PATH;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Api-Key", apiKey);

        WahaSendTextRequest body = new WahaSendTextRequest(session, chatId, text);
        HttpEntity<WahaSendTextRequest> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            log.info("[WAHA] sendText OK | chatId={} | status={}", chatId, response.getStatusCode());
        } catch (Exception e) {
            log.error("[WAHA] sendText FALHOU | chatId={} | url={} | error={}", chatId, url, e.getMessage(), e);
            throw new RuntimeException("Falha ao enviar mensagem WAHA: " + e.getMessage(), e);
        }
    }

    public void approveTemplate(Long id) {
        if (!wahaEnabled) {
            log.info("[WAHA DISABLED] Skipping approveTemplate | checklistId={}", id);
            return;
        }
        Checklist checklist = checklistRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Checklist não encontrado com ID: " + id));

        List<UserRegistration> usersRegistration = userResgistrationRepository.findByFlowId(checklist.getFlow().getId());

        String sentAt = LocalDateTime.now().format(DATE_FORMATTER);
        String templateName = checklist.getTemplateName() != null ? checklist.getTemplateName() : "-";

        for (UserRegistration userRegistration : usersRegistration) {
            Employee employee = userRegistration.getUser().getEmployee();

            String phone = employee.getCorporatePhoneNumber();
            if (phone == null || phone.isBlank()) {
                log.warn("[WHATSAPP] approveTemplate | No phone for user={}, skipping", userRegistration.getUser().getRegistrationNumber());
                continue;
            }

            if(phone.length() > 10) {
                phone = phone.substring(0, 2) + phone.substring(3);
            }

            String chatId = "55" + phone.replaceAll("\\D", "") + "@c.us";
            String message = buildApproveTemplateMessage(employee.getFullName(), checklist, templateName, sentAt);

            log.info("[WHATSAPP] approveTemplate | Sending to chatId={} checklistId={}", chatId, id);
            sendMessage(chatId, message);
        }
    }

    /**
     * ADDED: intervalo mínimo entre chamadas reais a {@link #GROUPS_PATH}. {@code groupFetchAllParticipating}
     * (usado internamente pelo WAHA nesta rota) é limitado pelo próprio WhatsApp ("rate-overlimit") — cachear
     * o resultado evita que cada usuário abrindo a tela de fluxo dispare uma nova chamada ao WAHA.
     */
    private static final long GROUPS_CACHE_TTL_MILLIS = 300_000; // 5 min

    private volatile List<WahaGroupDTO> cachedGroups = null;
    private volatile long cachedGroupsAtMillis = 0;

    public List<WahaGroupDTO> getGroups() {
        List<WahaGroupDTO> cached = cachedGroups;
        if (cached != null && (System.currentTimeMillis() - cachedGroupsAtMillis) < GROUPS_CACHE_TTL_MILLIS) {
            return cached;
        }
        synchronized (this) {
            cached = cachedGroups;
            if (cached != null && (System.currentTimeMillis() - cachedGroupsAtMillis) < GROUPS_CACHE_TTL_MILLIS) {
                return cached;
            }
            List<WahaGroupDTO> fresh = fetchGroupsFromWaha();
            if (fresh != null) {
                cachedGroups = fresh;
                cachedGroupsAtMillis = System.currentTimeMillis();
                return fresh;
            }
            // ADDED: fetch failed (e.g. WAHA rate-overlimit) — serve stale cache instead of hammering
            // WAHA again on the next call; fall back to empty list only if there is no cache yet.
            return cachedGroups != null ? cachedGroups : Collections.emptyList();
        }
    }

    /**
     * @return the parsed group list, or {@code null} if the WAHA call itself failed
     * (caller decides whether to fall back to a cached value or an empty list).
     */
    private List<WahaGroupDTO> fetchGroupsFromWaha() {
        String url = baseUrl + GROUPS_PATH;

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Api-Key", apiKey);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<Void> request = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map<String, WahaGroupResponse>> response = restTemplate.exchange(
                    url, HttpMethod.GET, request,
                    new ParameterizedTypeReference<Map<String, WahaGroupResponse>>() {}
            );
            Map<String, WahaGroupResponse> body = response.getBody();
            if (body == null || body.isEmpty()) {
                return Collections.emptyList();
            }

            log.info("WAHA groups fetched | total_groups={}", body.size());

            return body.values().stream()
                    .filter(data -> {
                        return data != null && OWNER_NUMBER.equals(data.ownerPn());
                    })
                    .map(data -> {
                        String groupId = data.id();
                        String groupName = data.subject();
                        return new WahaGroupDTO(groupId, groupName);
                    })
                    .toList();

        } catch (RestClientException e) {
            log.error("Failed to fetch WAHA groups | error={}", e.getMessage(), e);
            return null;
        }
    }

    private String buildApproveTemplateMessage(String fullName, Checklist checklist,
                                                String templateName, String sentAt) {
        return "*📢 NOVO CHECKLIST PARA ANÁLISE*\n\n"
                + "Olá *" + fullName + "*\n\n"
                + "O cadastro do checklist abaixo foi realizado e enviado para análise:\n\n"
                + "*DETALHES DO REGISTRO:*\n"
                + "• *Template:* " + templateName + "\n\n"
                + "*ORIGEM:*\n"
                + "• *Solicitante:* " + checklist.getCreatedBy() + "\n"
                + "• *Data do envio:* " + sentAt + "\n\n"
                + "Para mais detalhes, acesse o Change Over Control, no menu de Checklist - Cadastro.\n\n"
                + "*Change Over Control*";
    }

    /**
     * Envia mensagem via WhatsApp simulando comportamento humano:
     * sendSeen → startTyping → delay → stopTyping → sendText.
     * Usar este método para alertas de checklist (grupo).
     */
    public void sendMessageWithWahaFlow(String chatId, String text) {
        log.info("[WAHA] Iniciando fluxo de envio | chatId={} | chars={}", chatId, text.length());
        sendSeen(chatId);
        startTyping(chatId);
        waitTypingDelay();
        stopTyping(chatId);
        sendMessage(chatId, text);
        log.info("[WAHA] Fluxo de envio finalizado | chatId={}", chatId);
    }

    public void sendSeen(String chatId) {
        post(baseUrl + SEND_SEEN_PATH, new WahaChatRequest(session, chatId), "sendSeen", chatId);
    }

    public void startTyping(String chatId) {
        post(baseUrl + START_TYPING_PATH, new WahaChatRequest(session, chatId), "startTyping", chatId);
    }

    public void stopTyping(String chatId) {
        post(baseUrl + STOP_TYPING_PATH, new WahaChatRequest(session, chatId), "stopTyping", chatId);
    }

    private void waitTypingDelay() {
        int delayMs = ThreadLocalRandom.current().nextInt(TYPING_DELAY_MIN_MS, TYPING_DELAY_MAX_MS + 1);
        log.info("[WAHA] Aguardando simulação de digitação | delayMs={}", delayMs);
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void post(String url, Object body, String action, String chatId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Api-Key", apiKey);
        HttpEntity<Object> request = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            log.info("[WAHA] {} OK | chatId={} | status={}", action, chatId, response.getStatusCode());
        } catch (Exception e) {
            // Sinalizadores (sendSeen, startTyping, stopTyping) são não-críticos — loga mas não interrompe o fluxo
            log.error("[WAHA] {} FALHOU (não-crítico) | chatId={} | url={} | error={}", action, chatId, url, e.getMessage());
        }
    }

    private record WahaSendTextRequest(String session, String chatId, String text) {}

    private record WahaChatRequest(String session, String chatId) {}
}