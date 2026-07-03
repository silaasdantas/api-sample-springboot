package br.com.creditoperationprocessor.shared.config;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws")
public record AwsProperties(
        String region,
        URI endpointOverride,
        Credentials credentials,
        Sqs sqs,
        DynamoDb dynamodb
) {

    public record Credentials(String accessKey, String secretKey) {
    }

    public record Sqs(
            String queueName,
            String queueUrl,
            String dlqName,
            String dlqUrl,
            int visibilityTimeoutSeconds,
            int maxReceiveCount,
            int messageRetentionPeriodDays,
            Polling polling
    ) {
    }

    public record Polling(
            boolean enabled,
            int waitTimeSeconds,
            int maxNumberOfMessages,
            long fixedDelayMillis
    ) {
    }

    public record DynamoDb(
            String creditOperationTable,
            String creditOperationProcessingTable,
            int processingTtlDays
    ) {
    }
}
