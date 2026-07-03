package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.messaging.sqs;

import br.com.creditoperationprocessor.shared.config.AwsProperties;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageSystemAttributeName;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

@Component
public class SqsCreditOperationEventPoller {

    private static final Logger LOGGER = LoggerFactory.getLogger(SqsCreditOperationEventPoller.class);

    private final SqsClient sqsClient;
    private final AwsProperties properties;
    private final ProcessCreditOperationEventConsumer consumer;
    private volatile String resolvedQueueUrl;

    public SqsCreditOperationEventPoller(
            SqsClient sqsClient,
            AwsProperties properties,
            ProcessCreditOperationEventConsumer consumer
    ) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.consumer = consumer;
    }

    @Scheduled(fixedDelayString = "${aws.sqs.polling.fixed-delay-millis:1000}")
    public void poll() {
        var polling = properties.sqs().polling();
        if (polling == null || !polling.enabled()) {
            return;
        }

        List<Message> messages;
        try {
            messages = sqsClient.receiveMessage(ReceiveMessageRequest.builder()
                    .queueUrl(queueUrl())
                    .waitTimeSeconds(polling.waitTimeSeconds())
                    .maxNumberOfMessages(polling.maxNumberOfMessages())
                    .messageSystemAttributeNames(MessageSystemAttributeName.APPROXIMATE_RECEIVE_COUNT)
                    .build()).messages();
        } catch (SdkException exception) {
            LOGGER.warn("retryable AWS failure while polling SQS", exception);
            return;
        }

        for (var message : messages) {
            consumer.processMessage(message.body(), message.messageId(), message.receiptHandle(), receiveCount(message));
        }
    }

    private int receiveCount(Message message) {
        var rawCount = message.attributes().get(MessageSystemAttributeName.APPROXIMATE_RECEIVE_COUNT);
        if (rawCount == null || rawCount.isBlank()) {
            return 1;
        }
        try {
            return Integer.parseInt(rawCount);
        } catch (NumberFormatException exception) {
            return 1;
        }
    }

    private String queueUrl() {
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
}
