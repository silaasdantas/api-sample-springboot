package br.com.silas.creditoperationprocessor.features.creditoperation.processcreditoperationevent;

import java.time.Instant;

public record CreditOperationProcessingRecord(
        String eventId,
        String correlationId,
        String idOperacao,
        String idCliente,
        String messageId,
        ProcessingStatus statusProcessamento,
        Instant receivedAt,
        Instant processingStartedAt,
        Instant processingFinishedAt,
        Long processingDurationMs,
        int attempt,
        String failureReason,
        String rejectionReason,
        String payloadHash,
        String source,
        long expiresAt
) {
}
