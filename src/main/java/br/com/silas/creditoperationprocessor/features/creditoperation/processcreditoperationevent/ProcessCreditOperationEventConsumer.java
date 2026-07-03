package br.com.silas.creditoperationprocessor.features.creditoperation.processcreditoperationevent;

import br.com.silas.creditoperationprocessor.shared.config.AwsProperties;
import br.com.silas.creditoperationprocessor.shared.observability.LoggingUtils;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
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
        var status = useCase.execute(command);

        LoggingUtils.withCorrelationId(null, () -> LOGGER.info("credit operation event processed with status {}", status));

        if (status != ProcessingStatus.FAILED_RETRYABLE && receiptHandle != null && !receiptHandle.isBlank()) {
            sqsClient.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(queueUrl())
                    .receiptHandle(receiptHandle)
                    .build());
        }

        return status;
    }

    private String queueUrl() {
        if (properties.sqs().queueUrl() != null && !properties.sqs().queueUrl().isBlank()) {
            return properties.sqs().queueUrl();
        }
        return sqsClient.getQueueUrl(request -> request.queueName(properties.sqs().queueName())).queueUrl();
    }
}
