package com.foxconn.smtchangeover.exceptions.strategies;

public interface ExceptionHandlerStrategy {

    /**
     * Verifica se esta estratégia pode lidar com a exceção fornecida.
     *
     * @param ex A exceção lançada.
     * @return true se a estratégia for aplicável, false caso contrário.
     */
    boolean supports(Exception ex);

    /**
     * Gera a mensagem de erro formatada para a exceção.
     *
     * @param ex A exceção lançada.
     * @return A mensagem de erro para o cliente.
     */
    String handle(Exception ex);
}