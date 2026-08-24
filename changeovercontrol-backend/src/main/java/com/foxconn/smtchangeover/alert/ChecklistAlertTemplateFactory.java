package com.foxconn.smtchangeover.alert;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Seleciona templates de alerta de forma aleatória sem repetir o mesmo template
 * mais de 2 vezes antes que todos os demais tenham sido usados igualmente.
 *
 * Algoritmo de ciclo justo:
 * - Cada template pode ser usado no máximo 2 vezes por ciclo.
 * - Um novo ciclo começa apenas quando todos os 12 templates atingiram 2 usos.
 * - O estado reinicia a meia-noite (novo dia).
 */
@Slf4j
@Component
public class ChecklistAlertTemplateFactory {

    private static final int TEMPLATE_COUNT = ChecklistAlertTemplates.templateCount();
    private static final int MAX_USES_PER_CYCLE = 2;

    private final int[] usageCounts = new int[TEMPLATE_COUNT];
    private final Random random = new Random();
    private LocalDate lastResetDate = LocalDate.now();
    private int lastSelectedIndex = -1;

    /**
     * Seleciona o próximo índice de template de forma aleatória e justa,
     * respeitando o limite de 2 usos por ciclo.
     *
     * @return índice do template selecionado (0–11)
     */
    public synchronized int selectTemplateIndex() {
        resetIfNewDay();

        List<Integer> eligible = buildEligibleList();

        if (eligible.isEmpty()) {
            resetCycle();
            eligible = buildEligibleList();
        }

        // Remove o último template selecionado da pool quando houver outra opção,
        // garantindo que o mesmo template não seja enviado duas vezes em sequência.
        List<Integer> pool = eligible.size() > 1
                ? eligible.stream().filter(i -> i != lastSelectedIndex).toList()
                : eligible;

        int selected = pool.get(random.nextInt(pool.size()));
        usageCounts[selected]++;
        lastSelectedIndex = selected;
        log.debug("[AlertTemplate] Selected template {} | usageCounts={}", selected + 1, usageCountsSnapshot());
        return selected;
    }

    /**
     * Aplica o template selecionado com o contexto fornecido.
     */
    public String buildMessage(int templateIndex, ChecklistAlertTemplates.AlertContext ctx) {
        return ChecklistAlertTemplates.TEMPLATES[templateIndex].apply(ctx);
    }

    /**
     * Seleciona e aplica um template em uma única chamada.
     *
     * @return par (templateNumber 1-based, message)
     */
    public TemplateResult selectAndBuild(ChecklistAlertTemplates.AlertContext ctx) {
        int index = selectTemplateIndex();
        String message = buildMessage(index, ctx);
        return new TemplateResult(index + 1, message);
    }

    public record TemplateResult(int templateNumber, String message) {}

    private void resetIfNewDay() {
        LocalDate today = LocalDate.now();
        if (!today.equals(lastResetDate)) {
            resetCycle();
            lastResetDate = today;
            log.info("[AlertTemplate] Daily reset applied for {}", today);
        }
    }

    private void resetCycle() {
        for (int i = 0; i < TEMPLATE_COUNT; i++) {
            usageCounts[i] = 0;
        }
        lastSelectedIndex = -1;
        log.debug("[AlertTemplate] Cycle reset — all usage counts zeroed");
    }

    private List<Integer> buildEligibleList() {
        List<Integer> eligible = new ArrayList<>();
        for (int i = 0; i < TEMPLATE_COUNT; i++) {
            if (usageCounts[i] < MAX_USES_PER_CYCLE) {
                eligible.add(i);
            }
        }
        return eligible;
    }

    private String usageCountsSnapshot() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < TEMPLATE_COUNT; i++) {
            if (i > 0) sb.append(", ");
            sb.append(usageCounts[i]);
        }
        sb.append("]");
        return sb.toString();
    }
}
