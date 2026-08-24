package com.foxconn.smtchangeover.history.messageFormatter;

public interface HistoryMessageFormatter {
    /**
     * Verifica se esta estratégia pode formatar um objeto da classe fornecida.
     *
     * @param clazz A classe do objeto (ex: Bom.class).
     * @return true se a estratégia for aplicável, false caso contrário.
     */
    boolean supports(Class<?> clazz);

    /**
     * Gera a mensagem de histórico formatada.
     *
     * @param oldValue O estado anterior do objeto.
     * @param newValue O estado atual do objeto.
     * @return A mensagem de erro para o cliente.
     */
    String format(String propriedade, Object oldValue, Object newValue);
}