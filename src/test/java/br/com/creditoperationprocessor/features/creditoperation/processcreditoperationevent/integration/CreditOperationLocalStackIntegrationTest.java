package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.integration;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventCommand;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventUseCase;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.contract.CreditOperationEventValidator;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatusTransitionPolicy;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.ProcessingStatus;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.infrastructure.dynamodb.DynamoDbCreditOperationRepository;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.messaging.sqs.ProcessCreditOperationEventConsumer;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.messaging.sqs.SqsCreditOperationEventPoller;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.testsupport.CreditOperationTestData;
import br.com.creditoperationprocessor.shared.config.AwsProperties;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.sqs.SqsClient;

class CreditOperationLocalStackIntegrationTest {

    private static final String OPERATION_TABLE = "credit-operation-local";
    private static final String PROCESSING_TABLE = "credit-operation-processing-local";
    private static final String QUEUE = "sqs-monitoring-credit-operation.fifo";

    private static LocalStackContainer localStack;
    private static DynamoDbClient dynamoDbClient;
    private static SqsClient sqsClient;
    private static AwsProperties properties;
    private static ProcessCreditOperationEventUseCase useCase;
    private static SqsCreditOperationEventPoller poller;

    @BeforeAll
    static void setup() {
        Assumptions.assumeTrue(DockerClientFactory.instance().isDockerAvailable(), "Docker is required for LocalStack integration test");

        localStack = new LocalStackContainer(DockerImageName.parse("localstack/localstack:3.8.1"))
                .withServices(LocalStackContainer.Service.SQS, LocalStackContainer.Service.DYNAMODB);
        localStack.start();

        dynamoDbClient = DynamoDbClient.builder()
                .endpointOverride(localStack.getEndpointOverride(LocalStackContainer.Service.DYNAMODB))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("dummy", "dummy")))
                .region(Region.of(localStack.getRegion()))
                .build();
        sqsClient = SqsClient.builder()
                .endpointOverride(localStack.getEndpointOverride(LocalStackContainer.Service.SQS))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("dummy", "dummy")))
                .region(Region.of(localStack.getRegion()))
                .build();

        createTable(OPERATION_TABLE);
        createTable(PROCESSING_TABLE);
        sqsClient.createQueue(request -> request.queueName(QUEUE).attributesWithStrings(Map.of(
                "FifoQueue", "true",
                "ContentBasedDeduplication", "false"
        )));

        properties = new AwsProperties(
                localStack.getRegion(),
                URI.create(localStack.getEndpoint().toString()),
                new AwsProperties.Credentials("dummy", "dummy"),
                new AwsProperties.Sqs(QUEUE, null, "dlq.fifo", null, 60, 5, 4,
                        new AwsProperties.Polling(true, 1, 10, 1000)),
                new AwsProperties.DynamoDb(OPERATION_TABLE, PROCESSING_TABLE, 7)
        );
        useCase = new ProcessCreditOperationEventUseCase(
                new CreditOperationEventValidator(new com.fasterxml.jackson.databind.ObjectMapper().registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule()), jakarta.validation.Validation.buildDefaultValidatorFactory().getValidator()),
                new CreditOperationStatusTransitionPolicy(),
                new DynamoDbCreditOperationRepository(dynamoDbClient, properties)
        );
        poller = new SqsCreditOperationEventPoller(
                sqsClient,
                properties,
                new ProcessCreditOperationEventConsumer(useCase, sqsClient, properties)
        );
    }

    @AfterAll
    static void tearDown() {
        if (localStack != null) {
            localStack.stop();
        }
    }

    @Test
    void processesPendingEventAndKeepsIdempotency() {
        var queueUrl = sqsClient.getQueueUrl(request -> request.queueName(QUEUE)).queueUrl();

        sqsClient.sendMessage(request -> request
                .queueUrl(queueUrl)
                .messageGroupId(CreditOperationTestData.OPERATION_ID)
                .messageDeduplicationId(CreditOperationTestData.EVENT_ID)
                .messageBody(CreditOperationTestData.validPendingJson()));

        poller.poll();

        var secondStatus = useCase.execute(new ProcessCreditOperationEventCommand(
                CreditOperationTestData.validPendingJson(),
                "redelivered-message",
                "redelivered-receipt",
                2,
                Instant.now()
        ));

        assertThat(secondStatus).isEqualTo(ProcessingStatus.PROCESSED);

        var current = dynamoDbClient.getItem(request -> request
                .tableName(OPERATION_TABLE)
                .key(Map.of("PK", s("OPERATION#" + CreditOperationTestData.OPERATION_ID), "SK", s("CURRENT"))));
        var history = dynamoDbClient.getItem(request -> request
                .tableName(OPERATION_TABLE)
                .key(Map.of("PK", s("OPERATION#" + CreditOperationTestData.OPERATION_ID), "SK", s("STATUS_HISTORY#1#" + CreditOperationTestData.EVENT_ID))));
        var processing = dynamoDbClient.getItem(request -> request
                .tableName(PROCESSING_TABLE)
                .key(Map.of("PK", s("EVENT#" + CreditOperationTestData.EVENT_ID), "SK", s("PROCESSING"))));

        assertThat(current.item()).containsKey("statusAtual");
        assertThat(current.item().get("statusAtual").s()).isEqualTo("PENDENTE");
        assertThat(history.item()).containsKey("statusNovo");
        assertThat(processing.item().get("statusProcessamento").s()).isEqualTo("PROCESSED");

        var remainingMessages = sqsClient.receiveMessage(request -> request
                .queueUrl(queueUrl)
                .waitTimeSeconds(1)
                .maxNumberOfMessages(1)).messages();
        assertThat(remainingMessages).isEmpty();
    }

    private static void createTable(String tableName) {
        dynamoDbClient.createTable(request -> request
                .tableName(tableName)
                .attributeDefinitions(
                        AttributeDefinition.builder().attributeName("PK").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("SK").attributeType(ScalarAttributeType.S).build()
                )
                .keySchema(
                        KeySchemaElement.builder().attributeName("PK").keyType(KeyType.HASH).build(),
                        KeySchemaElement.builder().attributeName("SK").keyType(KeyType.RANGE).build()
                )
                .billingMode(BillingMode.PAY_PER_REQUEST));
    }

    private static AttributeValue s(String value) {
        return AttributeValue.builder().s(value).build();
    }
}
