package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.port.CreditOperationRepository;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.contract.CreditOperationEventValidator;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatusTransitionPolicy;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.ProcessingStatus;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.infrastructure.dynamodb.CreditOperationProcessingRecord;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.testsupport.CreditOperationTestData;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.validation.Validation;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ProcessCreditOperationEventUseCaseTest {

    private final CreditOperationRepository repository = Mockito.mock(CreditOperationRepository.class);
    private final ProcessCreditOperationEventUseCase useCase = new ProcessCreditOperationEventUseCase(
            new CreditOperationEventValidator(new ObjectMapper().registerModule(new JavaTimeModule()), Validation.buildDefaultValidatorFactory().getValidator()),
            new CreditOperationStatusTransitionPolicy(),
            repository
    );

    @Test
    void processesPendingEvent() {
        when(repository.findProcessing(CreditOperationTestData.EVENT_ID)).thenReturn(Optional.empty());
        when(repository.findCurrent(CreditOperationTestData.OPERATION_ID)).thenReturn(Optional.empty());

        var result = useCase.execute(new ProcessCreditOperationEventCommand(
                CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 1, Instant.now()));

        assertThat(result.status()).isEqualTo(ProcessingStatus.PROCESSED);
        verify(repository).persistPendingEvent(any(), any(), any());
    }

    @Test
    void doesNotMutateStateForDuplicateEvent() {
        when(repository.findProcessing(CreditOperationTestData.EVENT_ID)).thenReturn(Optional.of(new CreditOperationProcessingRecord(
                CreditOperationTestData.EVENT_ID,
                CreditOperationTestData.CORRELATION_ID,
                CreditOperationTestData.OPERATION_ID,
                "cliente-123",
                "message-1",
                ProcessingStatus.PROCESSED,
                Instant.now(),
                Instant.now(),
                Instant.now(),
                1L,
                1,
                null,
                null,
                "hash",
                "source",
                Instant.now().plusSeconds(60).getEpochSecond()
        )));

        var result = useCase.execute(new ProcessCreditOperationEventCommand(
                CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 1, Instant.now()));

        assertThat(result.status()).isEqualTo(ProcessingStatus.PROCESSED);
        verify(repository, never()).persistPendingEvent(any(), any(), any());
    }

    @Test
    void retryableFailureDoesNotBlockFutureRetry() {
        when(repository.findProcessing(CreditOperationTestData.EVENT_ID)).thenReturn(Optional.of(new CreditOperationProcessingRecord(
                CreditOperationTestData.EVENT_ID,
                CreditOperationTestData.CORRELATION_ID,
                CreditOperationTestData.OPERATION_ID,
                "cliente-123",
                "message-1",
                ProcessingStatus.FAILED_RETRYABLE,
                Instant.now(),
                Instant.now(),
                Instant.now(),
                1L,
                1,
                "timeout",
                null,
                "hash",
                "source",
                Instant.now().plusSeconds(60).getEpochSecond()
        )));
        when(repository.findCurrent(CreditOperationTestData.OPERATION_ID)).thenReturn(Optional.empty());

        var result = useCase.execute(new ProcessCreditOperationEventCommand(
                CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 2, Instant.now()));

        assertThat(result.status()).isEqualTo(ProcessingStatus.PROCESSED);
        verify(repository).persistPendingEvent(any(), any(), any());
    }

    @Test
    void invalidParseableContractRegistersFinalRejection() {
        var invalidCurrencyPayload = CreditOperationTestData.validPendingJson().replace("\"currency\": \"BRL\"", "\"currency\": \"USD\"");

        var result = useCase.execute(new ProcessCreditOperationEventCommand(
                invalidCurrencyPayload, "message-1", "receipt-1", 1, Instant.now()));

        assertThat(result.status()).isEqualTo(ProcessingStatus.REJECTED_INVALID_CONTRACT);
        verify(repository).persistRejectedProcessing(any());
        verify(repository, never()).persistPendingEvent(any(), any(), any());
    }
}
