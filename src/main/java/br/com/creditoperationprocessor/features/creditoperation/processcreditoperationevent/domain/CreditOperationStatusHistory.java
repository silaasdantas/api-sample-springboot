package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain;

import java.time.Instant;

public record CreditOperationStatusHistory(
        String idOperacao,
        String eventId,
        String correlationId,
        CreditOperationStatus statusAnterior,
        CreditOperationStatus statusNovo,
        long sequenciaStatus,
        Instant occurredAt,
        Instant processedAt,
        String source,
        String reason
) {
}
