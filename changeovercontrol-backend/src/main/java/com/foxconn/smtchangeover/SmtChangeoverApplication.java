package com.foxconn.smtchangeover;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;


@SpringBootApplication
@EnableJpaAuditing
@EnableScheduling
@EnableAsync
public class SmtChangeoverApplication {

    @PostConstruct
    public void init() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Manaus"));
    }

    public static void main(String[] args) {
        // O RestTemplate usa JdkClientHttpRequestFactory (java.net.http.HttpClient), cujo pool de
        // conexões keep-alive expira em 20 min por padrão. Servidores Node (ex.: WAHA) fecham
        // sockets ociosos após ~5s, causando "EOF reached while reading" ao reusar uma conexão
        // já fechada pelo peer em chamadas pouco frequentes (ex.: health check a cada 5 min).
        // Deve ser definido antes de qualquer HttpClient ser criado pelo contexto Spring.
        System.setProperty("jdk.httpclient.keepalive.timeout", "5");
        SpringApplication.run(SmtChangeoverApplication.class, args);
    }

}