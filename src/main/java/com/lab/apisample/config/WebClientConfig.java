package com.lab.apisample.config;

import com.lab.apisample.service.StsAuthService;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class WebClientConfig {

    private final StsAuthService stsAuthService;

    @Value("${apis.cadastral.base-url}")
    private String cadastralBaseUrl;

    @Value("${apis.cadastral.api-key}")
    private String cadastralApiKey;

    @Value("${apis.lambda.base-url}")
    private String lambdaBaseUrl;

    /** ========== BASE HTTP CLIENT (timeouts) ========== */
    private HttpClient httpClient() {
        return HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
                .responseTimeout(Duration.ofSeconds(5))
                .doOnConnected(conn ->
                        conn.addHandlerLast(new ReadTimeoutHandler(5))
                                .addHandlerLast(new WriteTimeoutHandler(5)));
    }

    /** ========== FILTER: INJETA TOKEN STS ========== */
    private ExchangeFilterFunction bearerAuthFilter() {
        log.info("Inserindo token no header...");
        return (request, next) -> stsAuthService.getAccessToken()
                .flatMap(token ->
                        next.exchange(
                                ClientRequest.from(request)
                                        .headers(h -> h.setBearerAuth(token))
                                        .build()
                        )
                );
    }

    /** ========== FILTER: HEADERS PADRÃO ITAÚ ========== */
    private ExchangeFilterFunction defaultHeaders(String gateway, String apiKey) {
        log.info("Inserindo headers...");
        return (request, next) ->
                next.exchange(
                        ClientRequest.from(request)
                                .headers(headers -> {
                                    headers.add("x-itau-gateway", gateway);
                                    if (apiKey != null) {
                                        headers.add("x-api-key", apiKey);
                                    }
                                })
                                .build()
                );
    }

    /** ===========================================================
     *  CLIENTE 1: API CADASTRAL (gateway + api-key)
     * =========================================================== */
    @Bean("cadastralApiClient")
    public WebClient cadastralApiClient() {

        return WebClient.builder()
                .baseUrl(cadastralBaseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient()))
                .filter(bearerAuthFilter())
                .filter(defaultHeaders("cadastral", cadastralApiKey))
                .build();
    }

    /** ===========================================================
     *  CLIENTE 2: LAMBDA STATUS (gateway sem api-key)
     * =========================================================== */
    @Bean("lambdaStatusApiClient")
    public WebClient lambdaStatusApiClient() {

        return WebClient.builder()
                .baseUrl(lambdaBaseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient()))
                .filter(bearerAuthFilter())
                .filter(defaultHeaders("lambda-status", null))
                .build();
    }
}