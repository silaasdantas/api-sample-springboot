package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.messaging.sqs;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventCommand;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventResult;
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
    private volatile String resolvedQueueUrl;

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
        ProcessCreditOperationEventResult result;

        try {
            result = useCase.execute(command);
        } catch (SdkException exception) {
            result = useCase.recordRetryableFailure(command, exception.getMessage());
            log(result, "retryable AWS failure while processing SQS message", exception);
            return ProcessingStatus.FAILED_RETRYABLE;
        } catch (RuntimeException exception) {
            result = useCase.recordRetryableFailure(command, exception.getMessage());
            log(result, "retryable unexpected failure while processing SQS message", exception);
            return ProcessingStatus.FAILED_RETRYABLE;
        }

        log(result, "credit operation event processed", null);

        if (shouldDelete(result.status(), receiptHandle)) {
            try {
                sqsClient.deleteMessage(DeleteMessageRequest.builder()
                        .queueUrl(queueUrl())
                        .receiptHandle(receiptHandle)
                        .build());
            } catch (SdkException exception) {
                log(result, "retryable AWS failure while deleting SQS message", exception);
                return ProcessingStatus.FAILED_RETRYABLE;
            }
        }

        return result.status();
    }

    private boolean shouldDelete(ProcessingStatus status, String receiptHandle) {
        return status.isFinal() && receiptHandle != null && !receiptHandle.isBlank();
    }

    String queueUrl() {
        var queueUrl = resolvedQueueUrl;
        if (queueUrl != null) {
            return queueUrl;
        }
        if (properties.sqs().queueUrl() != null && !properties.sqs().queueUrl().isBlank()) {
            resolvedQueueUrl = properties.sqs().queueUrl();
            return resolvedQueueUrl;
        }
        resolvedQueueUrl = sqsClient.getQueueUrl(request -> request.queueName(properties.sqs().queueName())).queueUrl();
        return resolvedQueueUrl;
    }

    private void log(ProcessCreditOperationEventResult result, String message, Exception exception) {
        LoggingUtils.withCorrelationId(result.correlationId(), () -> {
            if (exception == null) {
                LOGGER.info(
                        "{} status={} eventId={} idOperacao={} messageId={}",
                        message,
                        result.status(),
                        result.eventId(),
                        result.idOperacao(),
                        result.messageId()
                );
                return;
            }
            LOGGER.warn(
                    "{} status={} eventId={} idOperacao={} messageId={}",
                    message,
                    result.status(),
                    result.eventId(),
                    result.idOperacao(),
                    result.messageId(),
                    exception
            );
        });
    }
}
