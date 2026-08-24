package com.foxconn.smtchangeover.alert;

/**
 * 12 templates de mensagem WhatsApp para alertas de itens atrasados no checklist.
 * Cada template comunica a mesma informação com redação distinta para evitar
 * bloqueio por comportamento de bot no WhatsApp.
 *
 * Cada template é uma BiFunction que recebe o contexto de alerta e produz a mensagem.
 */
public final class ChecklistAlertTemplates {

    private ChecklistAlertTemplates() {}

    @FunctionalInterface
    public interface TemplateFunction {
        String apply(AlertContext ctx);
    }

    public record AlertContext(
            String responsibleName,
            String smtLine,
            String partNumber,
            String delayedItemsText,
            String overallDelayText,
            int itemCount
    ) {
        public boolean hasName() {
            return responsibleName != null && !responsibleName.isBlank();
        }

        public boolean isPlural() {
            return itemCount != 1;
        }
    }

    public static final TemplateFunction[] TEMPLATES = {
        // V1
        ctx -> {
            String header = ctx.hasName()
                    ? "⚠️ *Atenção, " + ctx.responsibleName() + "!*"
                    : "⚠️ *Atenção!*";
            String itemWord = ctx.isPlural() ? "atividades" : "atividade";
            return header + "\n"
                    + "O checklist na linha *" + ctx.smtLine() + "* (PN: " + ctx.partNumber() + ") possui "
                    + (ctx.isPlural() ? "as " : "a ") + itemWord + " "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + " em atraso.\n"
                    + "Acesse o Change Over Control › Checklist › Operador.";
        },

        // V2
        ctx -> {
            String header = ctx.hasName()
                    ? "⚠️ *" + ctx.responsibleName() + ", há itens pendentes!*"
                    : "⚠️ *Há itens pendentes!*";
            String itemWord = ctx.isPlural() ? "Atividades" : "Atividade";
            String suffix = ctx.isPlural() ? "atrasadas" : "atrasada";
            return header + "\n"
                    + "Linha *" + ctx.smtLine() + "* | PN: " + ctx.partNumber() + ". " + itemWord + " "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + " " + suffix + ". \n"
                    + "Change Over Control › Checklist › Operador para verificar.";
        },

        // V3
        ctx -> {
            String header = ctx.hasName()
                    ? "⚠️ *Alerta de atraso — " + ctx.responsibleName() + "*"
                    : "⚠️ *Alerta de atraso*";
            String prefix = ctx.isPlural() ? "Os itens" : "O item";
            String verb = ctx.isPlural() ? "estão atrasados" : "está atrasado";
            return header + "\n"
                    + "Linha: *" + ctx.smtLine() + "* | PN: *" + ctx.partNumber() + "*. " + prefix + " "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + " " + verb + ".\n"
                    + "Verifique no Change Over Control › Checklist › Operador.";
        },

        // V4
        ctx -> {
            String header = ctx.hasName()
                    ? "⚠️ *" + ctx.responsibleName() + ", verificar checklist!*"
                    : "⚠️ *Verificar checklist!*";
            String label = ctx.isPlural() ? "Atividades atrasadas" : "Atividade atrasada";
            return header + "\n"
                    + "*" + ctx.smtLine() + "* | PN: *" + ctx.partNumber() + "*. " + label + ": "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + ".\n"
                    + "Change Over Control › Checklist › Operador para detalhes.";
        },

        // V5
        ctx -> {
            String header = ctx.hasName()
                    ? "🔴 *" + ctx.responsibleName() + ", escalada!*"
                    : "🔴 *Escalada!*";
            String itemPhrase = ctx.isPlural() ? "as atividades" : "a atividade";
            return header + "\n"
                    + "Linha *" + ctx.smtLine() + "* (PN: " + ctx.partNumber() + ") segue com " + itemPhrase + " "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + " em atraso.\n"
                    + "Change Over Control › Checklist › Operador para informações.";
        },

        // V6
        ctx -> {
            String header = ctx.hasName()
                    ? "🔴 *Atenção, " + ctx.responsibleName() + "!*"
                    : "🔴 *Atenção!*";
            String itemPhrase = ctx.isPlural() ? "com os itens" : "com o item";
            String suffix = ctx.isPlural() ? "atrasados" : "atrasado";
            return header + "\n"
                    + "Linha *" + ctx.smtLine() + "* | PN: *" + ctx.partNumber() + "* " + itemPhrase + " "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + " " + suffix + ".\n"
                    + "A sua intervenção é necessária.\n"
                    + "Detalhes em Change Over Control › Checklist › Operador.";
        },

        // V7
        ctx -> {
            String header = ctx.hasName()
                    ? "🔴 *" + ctx.responsibleName() + " — intervenção necessária*"
                    : "🔴 *Intervenção necessária*";
            String itemPhrase = ctx.isPlural() ? "nas atividades" : "na atividade";
            return header + "\n"
                    + "Linha *" + ctx.smtLine() + "* | PN: *" + ctx.partNumber() + "*. Atraso persistente " + itemPhrase + " "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + ".\n"
                    + "Verifique em Change Over Control › Checklist › Operador.";
        },

        // V8
        ctx -> {
            String header = ctx.hasName()
                    ? "🔴 *Escalada — " + ctx.responsibleName() + "*"
                    : "🔴 *Escalada*";
            String itemWord = ctx.isPlural() ? "Itens" : "Item";
            return header + "\n"
                    + "Linha: *" + ctx.smtLine() + "* | PN: *" + ctx.partNumber() + "*. " + itemWord + " "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + " em atraso. Ação requerida.\n"
                    + "Change Over Control › Checklist › Operador para verificar.";
        },

        // V9
        ctx -> {
            String header = ctx.hasName()
                    ? "🚨 *" + ctx.responsibleName() + ", checklist em escalada!*"
                    : "🚨 *Escalada de Checklist!*";
            String itemPhrase = ctx.isPlural() ? "as atividades" : "a atividade";
            return header + "\n"
                    + "Linha *" + ctx.smtLine() + "* (PN: " + ctx.partNumber() + ") persiste com " + itemPhrase + " "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + " em atraso.\n"
                    + "Change Over Control › Checklist › Operador.";
        },

        // V10
        ctx -> {
            String header = ctx.hasName()
                    ? "🚨 *Atenção, " + ctx.responsibleName() + " — alerta importante!*"
                    : "🚨 *Atenção — alerta importante!*";
            String label = ctx.isPlural() ? "Atividades em atraso" : "Atividade em atraso";
            return header + "\n"
                    + "Linha *" + ctx.smtLine() + "* | PN: *" + ctx.partNumber() + "*. " + label + ": "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + ". Intervenção necessária.\n"
                    + "Verificar em Change Over Control › Checklist › Operador.";
        },

        // V11
        ctx -> {
            String header = ctx.hasName()
                    ? "🚨 *" + ctx.responsibleName() + " — alerta*"
                    : "🚨 *Alerta*";
            String label = ctx.isPlural() ? "Com atividades atrasadas" : "Com atividade atrasada";
            return header + "\n"
                    + "Linha *" + ctx.smtLine() + "* | PN: *" + ctx.partNumber() + "*. " + label + ": "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + ". Intervenção necessária.\n"
                    + "Change Over Control › Checklist › Operador para informações.";
        },

        // V12
        ctx -> {
            String header = ctx.hasName()
                    ? "🚨 *" + ctx.responsibleName() + "*"
                    : "🚨";
            String itemWord = ctx.isPlural() ? "itens" : "item";
            return header + "\n"
                    + "Linha: *" + ctx.smtLine() + "* | PN: *" + ctx.partNumber() + "*. Situação de atraso: " + itemWord + " "
                    + ctx.delayedItemsText() + ctx.overallDelayText() + ". Ação requerida.\n"
                    + "Detalhes em Change Over Control › Checklist › Operador.";
        }
    };

    public static int templateCount() {
        return TEMPLATES.length;
    }
}
