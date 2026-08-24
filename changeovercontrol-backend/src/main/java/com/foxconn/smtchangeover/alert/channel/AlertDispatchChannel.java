package com.foxconn.smtchangeover.alert.channel;

import com.foxconn.smtchangeover.model.ChecklistAlertSendLog;

/**
 * Interface para canais de despacho de alertas de checklist.
 * Implementar para cada canal suportado (WhatsApp, e-mail, etc.).
 * Preparado para extensão futura sem alteração do fluxo principal.
 */
public interface AlertDispatchChannel {

    /**
     * Tenta enviar o alerta pelo canal e retorna o log resultante (SENT ou FAILED).
     *
     * @param payload dados do alerta a enviar
     * @return log com status e detalhes do envio
     */
    ChecklistAlertSendLog dispatch(AlertPayload payload);

    /**
     * Informa se o canal está habilitado para o payload fornecido
     * (ex.: WhatsApp requer groupId; e-mail requer destinatários).
     */
    boolean isApplicable(AlertPayload payload);
}
