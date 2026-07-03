package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.messaging.sqs;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventCommand;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventUseCase;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.ProcessingStatus;
import br.com.creditoperationprocessor.shared.config.AwsProperties;
import br.com.creditoperationprocessor.shared.observability.LoggingUtils;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;

@Component
public class ProcessCreditOperationEventConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessCreditOperationEventConsumer.class);

    private final ProcessCreditOperationEventUseCase useCase;
    private final SqsClient sqsClient;
    private final AwsProperties properties;

    public ProcessCreditOperationEventConsumer(
            ProcessCreditOperationEventUseCase useCase,
            SqsClient sqsClient,
            AwsProperties properties
    ) {
        this.useCase = useCase;
        this.sqsClient = sqsClient;
        this.properties = properties;
    }

    public ProcessingStatus processMessage(String rawPayload, String messageId, String receiptHandle, int attempt) {
        var command = new ProcessCreditOperationEventCommand(rawPayload, messageId, receiptHandle, attempt, Instant.now());
        ProcessingStatus status;

        try {
            status = useCase.execute(command);
        } catch (SdkException exception) {
            LOGGER.warn("retryable AWS failure while processing SQS message {}", messageId, exception);
            return ProcessingStatus.FAILED_RETRYABLE;
        } catch (RuntimeException exception) {
            LOGGER.warn("retryable unexpected failure while processing SQS message {}", messageId, exception);
            return ProcessingStatus.FAILED_RETRYABLE;
        }

        LoggingUtils.withCorrelationId(null, () -> LOGGER.info("credit operation event processed with status {}", status));

        if (shouldDelete(status, receiptHandle)) {
            try {
                sqsClient.deleteMessage(DeleteMessageRequest.builder()
                        .queueUrl(queueUrl())
                        .receiptHandle(receiptHandle)
                        .build());
            } catch (SdkException exception) {
                LOGGER.warn("retryable AWS failure while deleting SQS message {}", messageId, exception);
                return ProcessingStatus.FAILED_RETRYABLE;
            }
        }

        return status;
    }

    private boolean shouldDelete(ProcessingStatus status, String receiptHandle) {
        return status.isFinal() && receiptHandle != null && !receiptHandle.isBlank();
    }

    String queueUrl() {
        if (properties.sqs().queueUrl() != null && !properties.sqs().queueUrl().isBlank()) {
            return properties.sqs().queueUrl();
        }
        return sqsClient.getQueueUrl(request -> request.queueName(properties.sqs().queueName())).queueUrl();
    }
}
