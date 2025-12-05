package com.lab.apisample.service;

import com.lab.apisample.model.response.ElegibilidadeResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

@Service
@Slf4j
public class ElegibilidadeService {

    private final WebClient cadastralClient;
    private final WebClient lambdaClient;

    public ElegibilidadeService(
            @Qualifier("cadastralApiClient") WebClient cadastralClient,
            @Qualifier("lambdaStatusApiClient") WebClient lambdaClient) {
        this.cadastralClient = cadastralClient;
        this.lambdaClient = lambdaClient;
    }


    /**
     * ===========================================================
     * MÉTODO PRINCIPAL DA REGRA DE ELEGIBILIDADE
     * ===========================================================
     */
    public Mono<ElegibilidadeResponse> avaliarElegibilidade(String idCliente, String idConta, String idEmpresaPagadora) {

        log.info("[ELEGIBILIDADE] Iniciando avaliação para cliente {}", idCliente);

        Mono<String> cadastroMono = buscarCadastro(idCliente);      // Com retry + circuit breaker
        Mono<String> statusMono = buscarStatusLambda(idCliente);    // Com fallback simples

        return Mono.zip(cadastroMono, statusMono)
                .map(tuple -> {
                    String cadastro = tuple.getT1();
                    String status = tuple.getT2();

                    log.info("[ELEGIBILIDADE] Cadastro={}, Status={}", cadastro, status);

                    return aplicarRegras(cadastro, status);
                })
                .doOnError(ex -> log.error("[ELEGIBILIDADE] Erro inesperado", ex))
                .onErrorReturn(new ElegibilidadeResponse(false, "ERRO_INTERNO", null));
    }


    @Retry(name = "cadastralApi", fallbackMethod = "fallbackCadastro")
    @CircuitBreaker(name = "cadastralApi", fallbackMethod = "fallbackCadastro")
    public  Mono<String> buscarCadastro(String idCliente) {

        return cadastralClient
                .get()
                .uri(uriBuilder -> uriBuilder.path("/cadastro/{idCliente}").build(idCliente))
                .retrieve()
                .bodyToMono(String.class)
                .doOnNext(r -> log.info("[CADASTRAL] Resposta={}", r));
    }

    public  Mono<String> fallbackCadastro(String idCliente, Throwable ex) {
        log.error("[CADASTRAL] Fallback acionado. Erro: {}", ex.toString());
        return Mono.just("CADASTRO_INDISPONIVEL");
    }

    public  Mono<String> buscarStatusLambda(String idCliente) {
        return lambdaClient
                .get()
                .uri(uriBuilder -> uriBuilder.path("/status/{idCliente}")
                        .build(idCliente))
                .retrieve()
                .bodyToMono(String.class)
                .doOnNext(r -> log.info("[LAMBDA] Resposta={}", r))
                .onErrorResume(ex -> {
                    log.error("Erro no lambda status", ex);
                    return Mono.just("STATUS_INDISPONIVEL");
                });
    }

    public  ElegibilidadeResponse aplicarRegras(String cadastro, String status) {

        boolean elegivel = cadastro.contains("ATIVO") && status.contains("OK");

        if (!elegivel) {
            return new ElegibilidadeResponse(false, "Cliente não elegível", null);
        }

        return new ElegibilidadeResponse(true, null, "PUBLICO_GERAL");
    }
}