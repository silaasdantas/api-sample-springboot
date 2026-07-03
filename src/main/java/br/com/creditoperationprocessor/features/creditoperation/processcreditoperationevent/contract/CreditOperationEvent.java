package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.contract;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatus;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditType;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.MoneyValue;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

public record CreditOperationEvent(
        @NotBlank String schemaVersion,
        @NotBlank String eventId,
        @NotBlank String correlationId,
        @NotBlank String idOperacao,
        @NotBlank String idCliente,
        @NotBlank String idConta,
        @NotNull CreditType tipoCredito,
        @Valid @NotNull MoneyValue valorSolicitado,
        @NotNull LocalDate dataSolicitacao,
        CreditOperationStatus statusAnteriorEsperado,
        @NotNull CreditOperationStatus status,
        @NotNull @Positive Long sequenciaStatus,
        @NotNull Instant occurredAt,
        @NotBlank String source,
        String reason,
        Map<String, Object> metadata
) {
}
