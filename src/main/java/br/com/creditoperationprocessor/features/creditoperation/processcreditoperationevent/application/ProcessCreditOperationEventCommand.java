package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application;

import java.time.Instant;

public record ProcessCreditOperationEventCommand(
        String rawPayload,
        String messageId,
        String receiptHandle,
        int attempt,
        Instant receivedAt
) {
}
