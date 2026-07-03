package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.port;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationState;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatusHistory;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.infrastructure.dynamodb.CreditOperationProcessingRecord;
import java.util.Optional;

public interface CreditOperationRepository {

    Optional<CreditOperationState> findCurrent(String idOperacao);

    Optional<CreditOperationProcessingRecord> findProcessing(String eventId);

    void persistPendingEvent(
            CreditOperationState state,
            CreditOperationStatusHistory history,
            CreditOperationProcessingRecord processingRecord
    );

    void persistStatusTransition(
            CreditOperationState previousState,
            CreditOperationState nextState,
            CreditOperationStatusHistory history,
            CreditOperationProcessingRecord processingRecord
    );

    void persistRejectedProcessing(CreditOperationProcessingRecord processingRecord);

    void persistRetryableFailure(CreditOperationProcessingRecord processingRecord);
}
