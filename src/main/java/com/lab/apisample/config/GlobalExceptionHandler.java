//package com.lab.apisample.config;
//
//import com.lab.apisample.model.response.ErrorResponse;
//import jakarta.validation.ConstraintViolationException;
//import lombok.extern.slf4j.Slf4j;
//
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//
//import org.springframework.web.bind.annotation.ExceptionHandler;
//import org.springframework.web.bind.annotation.RestControllerAdvice;
//
//import org.springframework.web.reactive.function.client.WebClientResponseException;
//import org.springframework.web.server.ResponseStatusException;
//import org.springframework.web.server.ServerWebExchange;
//
//import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
//
//import java.time.LocalDateTime;
//
//@Slf4j
//@RestControllerAdvice
//public class GlobalExceptionHandler {
//
//    // =========================================================================
//    // VALIDAÇÕES DO SPRING (ex: @NotBlank, @Size, etc.)
//    // =========================================================================
//    @ExceptionHandler(ConstraintViolationException.class)
//    public ResponseEntity<ErrorResponse> handleValidationException(
//            ConstraintViolationException ex,
//            ServerWebExchange exchange) {
//
//        log.warn("[VALIDAÇÃO] {}", ex.getMessage());
//
//        return buildError(
//                HttpStatus.BAD_REQUEST,
//                "Parâmetros inválidos",
//                ex.getMessage(),
//                pathOf(exchange)
//        );
//    }
//
//    // =========================================================================
//    // ERROS CONTROLADOS VIA ResponseStatusException
//    // =========================================================================
//    @ExceptionHandler(ResponseStatusException.class)
//    public ResponseEntity<ErrorResponse> handleResponseStatusException(
//            ResponseStatusException ex,
//            ServerWebExchange exchange) {
//
//        log.error("[ERRO_CONTROLADO] {}", ex.getMessage());
//
//        return buildError(
//                ex.getStatusCode(),
//                ex.getReason(),
//                ex.getMessage(),
//                pathOf(exchange)
//        );
//    }
//
//    // =========================================================================
//    // ERROS DE INTEGRAÇÃO (WebClient)
//    // =========================================================================
//    @ExceptionHandler(WebClientResponseException.class)
//    public ResponseEntity<ErrorResponse> handleWebClientError(
//            WebClientResponseException ex,
//            ServerWebExchange exchange) {
//
//        log.error("[INTEGRAÇÃO] HTTP {} → {}",
//                ex.getStatusCode().value(),
//                ex.getResponseBodyAsString());
//
//        return buildError(
//                ex.getStatusCode(),
//                "Erro ao chamar serviço externo",
//                ex.getMessage(),
//                pathOf(exchange)
//        );
//    }
//
//    // =========================================================================
//    // CIRCUIT BREAKER ABERTO (Resilience4j)
//    // =========================================================================
//    @ExceptionHandler(CallNotPermittedException.class)
//    public ResponseEntity<ErrorResponse> handleCircuitBreakerOpen(
//            CallNotPermittedException ex,
//            ServerWebExchange exchange) {
//
//        log.error("[CB-ABERTO] Circuit Breaker bloqueou chamadas: {}", ex.toString());
//
//        return buildError(
//                HttpStatus.SERVICE_UNAVAILABLE,
//                "Serviço temporariamente indisponível",
//                "Circuit Breaker aberto",
//                pathOf(exchange)
//        );
//    }
//
//    // =========================================================================
//    // ERRO GENÉRICO (500)
//    // =========================================================================
//    @ExceptionHandler(Exception.class)
//    public ResponseEntity<ErrorResponse> handleGenericException(
//            Exception ex,
//            ServerWebExchange exchange) {
//
//        log.error("[ERRO_FATAL] Erro inesperado", ex);
//
//        return buildError(
//                HttpStatus.INTERNAL_SERVER_ERROR,
//                "Erro interno no servidor",
//                ex.getMessage(),
//                pathOf(exchange)
//        );
//    }
//
//    // =========================================================================
//    // MÉTODO CENTRAL DE CONSTRUÇÃO DO ERRO
//    // =========================================================================
//    private ResponseEntity<ErrorResponse> buildError(
//            HttpStatus status,
//            String error,
//            String message,
//            String path) {
//
//        return ResponseEntity.status(status)
//                .body(ErrorResponse.builder()
//                        .timestamp(LocalDateTime.now())
//                        .status(status.value())
//                        .error(error)
//                        .message(message)
//                        .path(path)
//                        .build()
//                );
//    }
//
//    // =========================================================================
//    // FUNÇÃO PARA EXTRAIR O PATH
//    // =========================================================================
//    private String pathOf(ServerWebExchange exchange) {
//        return exchange.getRequest().getURI().getPath();
//    }
//}
