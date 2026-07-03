package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.messaging.sqs;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.testsupport.CreditOperationTestData;
import br.com.creditoperationprocessor.shared.config.AwsProperties;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageSystemAttributeName;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;

class SqsCreditOperationEventPollerTest {

    private static final String QUEUE_URL = "http://localhost:4566/000000000000/sqs-monitoring-credit-operation.fifo";

    private final SqsClient sqsClient = Mockito.mock(SqsClient.class);
    private final ProcessCreditOperationEventConsumer consumer = Mockito.mock(ProcessCreditOperationEventConsumer.class);

    @Test
    void pollsSqsWithLongPollingAndDelegatesMessages() {
        var message = Message.builder()
                .body(CreditOperationTestData.validPendingJson())
                .messageId("message-1")
                .receiptHandle("receipt-1")
                .attributes(Map.of(MessageSystemAttributeName.APPROXIMATE_RECEIVE_COUNT, "3"))
                .build();
        when(sqsClient.receiveMessage(any(ReceiveMessageRequest.class)))
                .thenReturn(ReceiveMessageResponse.builder().messages(message).build());

        new SqsCreditOperationEventPoller(sqsClient, properties(true), consumer).poll();

        var request = ArgumentCaptor.forClass(ReceiveMessageRequest.class);
        verify(sqsClient).receiveMessage(request.capture());
        verify(consumer).processMessage(CreditOperationTestData.validPendingJson(), "message-1", "receipt-1", 3);
        org.assertj.core.api.Assertions.assertThat(request.getValue().queueUrl()).isEqualTo(QUEUE_URL);
        org.assertj.core.api.Assertions.assertThat(request.getValue().waitTimeSeconds()).isEqualTo(20);
        org.assertj.core.api.Assertions.assertThat(request.getValue().maxNumberOfMessages()).isEqualTo(10);
    }

    @Test
    void doesNotPollWhenPollingIsDisabled() {
        new SqsCreditOperationEventPoller(sqsClient, properties(false), consumer).poll();

        verify(sqsClient, never()).receiveMessage(any(ReceiveMessageRequest.class));
        verify(consumer, never()).processMessage(any(), any(), any(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void doesNotDelegateWhenReceiveMessageFails() {
        when(sqsClient.receiveMessage(any(ReceiveMessageRequest.class))).thenThrow(SdkClientException.create("timeout"));

        new SqsCreditOperationEventPoller(sqsClient, properties(true), consumer).poll();

        verify(consumer, never()).processMessage(any(), any(), any(), org.mockito.ArgumentMatchers.anyInt());
    }

    private AwsProperties properties(boolean pollingEnabled) {
        return new AwsProperties(
                "us-east-1",
                null,
                null,
                new AwsProperties.Sqs("sqs-monitoring-credit-operation.fifo", QUEUE_URL, "dlq.fifo", null, 60, 5, 4,
                        new AwsProperties.Polling(pollingEnabled, 20, 10, 1000)),
                new AwsProperties.DynamoDb("credit-operation-local", "credit-operation-processing-local", 7)
        );
    }
}
