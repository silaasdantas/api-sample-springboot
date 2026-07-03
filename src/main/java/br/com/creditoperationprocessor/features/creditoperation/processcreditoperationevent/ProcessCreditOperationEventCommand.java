package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent;

import java.time.Instant;

public record ProcessCreditOperationEventCommand(
        String rawPayload,
        String messageId,
        String receiptHandle,
        int attempt,
        Instant receivedAt
) {
}
