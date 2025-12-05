package com.lab.apisample.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Service
@Slf4j
public class StsAuthService {

    private final WebClient webClient;

    private Mono<String> cachedTokenMono;

    @Value("${sts.url}")
    private String stsUrl;

    @Value("${sts.client-id}")
    private String clientId;

    @Value("${sts.client-secret}")
    private String clientSecret;

    public StsAuthService() {
        this.webClient = WebClient.builder().build();
    }

    /** ===========================================================
     *  Método público usado pelo WebClientConfig
     * =========================================================== */
    public Mono<String> getAccessToken() {

        // Se já existe token cacheado → retorna ele
        if (cachedTokenMono != null) {
            return cachedTokenMono;
        }

        log.info("Buscando token STS...");

        // Senão → cria o Mono cacheado
        cachedTokenMono = requestNewToken()
                .doOnNext(token -> log.info("Novo token STS obtido"))
                .cache(Duration.ofSeconds(300)); // cache por 5 minutos (mock)

        return cachedTokenMono;
    }

    /** ===========================================================
     *  Chamada ao STS Real
     * =========================================================== */
    private Mono<String> requestNewToken() {

        // IMPORTANTE: Aqui é mockado, mas depois substituímos pela chamada real.

        return webClient.post()
                .uri(stsUrl)
                .bodyValue("grant_type=client_credentials&client_id=" + clientId + "&client_secret=" + clientSecret)
                .retrieve()
                .bodyToMono(String.class)
                .map(tokenResponse -> "mocked-access-token"); // Aqui vamos parsear JSON real depois
    }
}