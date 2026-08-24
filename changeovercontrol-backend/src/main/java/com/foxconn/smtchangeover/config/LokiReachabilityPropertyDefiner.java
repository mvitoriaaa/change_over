package com.foxconn.smtchangeover.config;

import ch.qos.logback.core.PropertyDefinerBase;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;

/**
 * Resolvida pelo logback-spring.xml antes de decidir se o appender do Loki é ativado.
 * Só retorna a LOKI_URL se o host estiver de fato alcançável (endereço de rede privada,
 * só acessível na rede corporativa) — caso contrário retorna vazio, e o appender do Loki
 * vira NOPAppender. Evita que a aplicação fique tentando enviar logs indefinidamente
 * (e poluindo o console local) quando rodando fora da rede corporativa.
 */
public class LokiReachabilityPropertyDefiner extends PropertyDefinerBase {

    private static final int CONNECT_TIMEOUT_MS = 500;

    @Override
    public String getPropertyValue() {
        String url = System.getenv("LOKI_URL");
        if (url == null || url.isBlank()) {
            return "";
        }

        try {
            URI uri = URI.create(url);
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(uri.getHost(), uri.getPort()), CONNECT_TIMEOUT_MS);
            }
            return url;
        } catch (Exception e) {
            return "";
        }
    }
}
