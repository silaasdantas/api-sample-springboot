package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.ProcessingStatus;

public record ProcessCreditOperationEventResult(
        ProcessingStatus status,
        String eventId,
        String correlationId,
        String idOperacao,
        String messageId
) {

    public static ProcessCreditOperationEventResult withoutEvent(
            ProcessingStatus status,
            String messageId
    ) {
        return new ProcessCreditOperationEventResult(status, null, null, null, messageId);
    }
}
