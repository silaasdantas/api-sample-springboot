package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain;

public enum ProcessingStatus {
    RECEIVED,
    PROCESSING,
    PROCESSED,
    REJECTED_OUT_OF_ORDER,
    REJECTED_INVALID_CONTRACT,
    REJECTED_INVALID_TRANSITION,
    FAILED_RETRYABLE,
    FAILED_NON_RETRYABLE,
    SENT_TO_DLQ;

    public boolean isFinal() {
        return this == PROCESSED
                || this == REJECTED_OUT_OF_ORDER
                || this == REJECTED_INVALID_CONTRACT
                || this == REJECTED_INVALID_TRANSITION
                || this == FAILED_NON_RETRYABLE
                || this == SENT_TO_DLQ;
    }
}
