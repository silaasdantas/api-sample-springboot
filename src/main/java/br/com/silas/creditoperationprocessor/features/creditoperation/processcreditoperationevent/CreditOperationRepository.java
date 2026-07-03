package br.com.silas.creditoperationprocessor.features.creditoperation.processcreditoperationevent;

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
}
