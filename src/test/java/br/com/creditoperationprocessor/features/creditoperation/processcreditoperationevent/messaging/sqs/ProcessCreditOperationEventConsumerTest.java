package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.messaging.sqs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventResult;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventUseCase;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.ProcessingStatus;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.testsupport.CreditOperationTestData;
import br.com.creditoperationprocessor.shared.config.AwsProperties;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;

class ProcessCreditOperationEventConsumerTest {

    private static final String QUEUE_URL = "http://localhost:4566/000000000000/sqs-monitoring-credit-operation.fifo";

    private final ProcessCreditOperationEventUseCase useCase = Mockito.mock(ProcessCreditOperationEventUseCase.class);
    private final SqsClient sqsClient = Mockito.mock(SqsClient.class);
    private final ProcessCreditOperationEventConsumer consumer = new ProcessCreditOperationEventConsumer(useCase, sqsClient, properties());

    @Test
    void deletesMessageAfterSuccessfulProcessing() {
        when(useCase.execute(any())).thenReturn(result(ProcessingStatus.PROCESSED));

        var status = consumer.processMessage(CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 1);

        assertThat(status).isEqualTo(ProcessingStatus.PROCESSED);
        verify(sqsClient).deleteMessage(any(DeleteMessageRequest.class));
    }

    @Test
    void deletesMessageAfterFinalRejection() {
        when(useCase.execute(any())).thenReturn(result(ProcessingStatus.REJECTED_OUT_OF_ORDER));

        var status = consumer.processMessage(CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 1);

        assertThat(status).isEqualTo(ProcessingStatus.REJECTED_OUT_OF_ORDER);
        verify(sqsClient).deleteMessage(any(DeleteMessageRequest.class));
    }

    @Test
    void doesNotDeleteMessageAfterRetryableFailureStatus() {
        when(useCase.execute(any())).thenReturn(result(ProcessingStatus.FAILED_RETRYABLE));

        var status = consumer.processMessage(CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 1);

        assertThat(status).isEqualTo(ProcessingStatus.FAILED_RETRYABLE);
        verify(sqsClient, never()).deleteMessage(any(DeleteMessageRequest.class));
    }

    @Test
    void doesNotDeleteMessageWhenUseCaseThrowsRetryableAwsFailure() {
        when(useCase.execute(any())).thenThrow(SdkClientException.create("timeout"));
        when(useCase.recordRetryableFailure(any(), any())).thenReturn(result(ProcessingStatus.FAILED_RETRYABLE));

        var status = consumer.processMessage(CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 1);

        assertThat(status).isEqualTo(ProcessingStatus.FAILED_RETRYABLE);
        verify(sqsClient, never()).deleteMessage(any(DeleteMessageRequest.class));
    }

    @Test
    void returnsRetryableWhenDeleteFailsAfterPersistence() {
        when(useCase.execute(any())).thenReturn(result(ProcessingStatus.PROCESSED));
        when(sqsClient.deleteMessage(any(DeleteMessageRequest.class))).thenThrow(SdkClientException.create("sqs unavailable"));

        var status = consumer.processMessage(CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 1);

        assertThat(status).isEqualTo(ProcessingStatus.FAILED_RETRYABLE);
    }

    @Test
    void deletesMessageAfterFinalDuplicate() {
        when(useCase.execute(any())).thenReturn(result(ProcessingStatus.PROCESSED));

        var status = consumer.processMessage(CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 2);

        assertThat(status).isEqualTo(ProcessingStatus.PROCESSED);
        verify(sqsClient).deleteMessage(any(DeleteMessageRequest.class));
    }

    @Test
    void deletesMessageAfterInvalidContractRejection() {
        when(useCase.execute(any())).thenReturn(result(ProcessingStatus.REJECTED_INVALID_CONTRACT));

        var status = consumer.processMessage(CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 1);

        assertThat(status).isEqualTo(ProcessingStatus.REJECTED_INVALID_CONTRACT);
        verify(sqsClient).deleteMessage(any(DeleteMessageRequest.class));
    }

    @Test
    void doesNotDeleteMessageWhenUnexpectedInfrastructureExceptionHappens() {
        when(useCase.execute(any())).thenThrow(new IllegalStateException("dynamodb unavailable"));
        when(useCase.recordRetryableFailure(any(), any())).thenReturn(result(ProcessingStatus.FAILED_RETRYABLE));

        var status = consumer.processMessage(CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 1);

        assertThat(status).isEqualTo(ProcessingStatus.FAILED_RETRYABLE);
        verify(sqsClient, never()).deleteMessage(any(DeleteMessageRequest.class));
    }

    private AwsProperties properties() {
        return new AwsProperties(
                "us-east-1",
                null,
                null,
                new AwsProperties.Sqs("sqs-monitoring-credit-operation.fifo", QUEUE_URL, "dlq.fifo", null, 60, 5, 4,
                        new AwsProperties.Polling(true, 20, 10, 1000)),
                new AwsProperties.DynamoDb("credit-operation-local", "credit-operation-processing-local", 7)
        );
    }

    private ProcessCreditOperationEventResult result(ProcessingStatus status) {
        return new ProcessCreditOperationEventResult(
                status,
                CreditOperationTestData.EVENT_ID,
                CreditOperationTestData.CORRELATION_ID,
                CreditOperationTestData.OPERATION_ID,
                "message-1"
        );
    }
}
