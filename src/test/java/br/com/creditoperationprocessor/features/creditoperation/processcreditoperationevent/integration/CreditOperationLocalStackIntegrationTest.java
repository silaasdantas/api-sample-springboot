package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.integration;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventCommand;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.ProcessCreditOperationEventResult;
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
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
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
    @SuppressWarnings("resource")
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
                "ContentBasedDeduplication", "false",
                "VisibilityTimeout", "1"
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
        if (sqsClient != null) {
            sqsClient.close();
        }
        if (dynamoDbClient != null) {
            dynamoDbClient.close();
        }
        if (localStack != null) {
            localStack.close();
        }
    }

    @Test
    void processesPendingTransitionDuplicateAndOutOfOrderEvents() {
        var queueUrl = sqsClient.getQueueUrl(request -> request.queueName(QUEUE)).queueUrl();

        sqsClient.sendMessage(request -> request
                .queueUrl(queueUrl)
                .messageGroupId(CreditOperationTestData.OPERATION_ID)
                .messageDeduplicationId(CreditOperationTestData.EVENT_ID)
                .messageBody(CreditOperationTestData.validPendingJson()));

        poller.poll();

        var secondResult = useCase.execute(new ProcessCreditOperationEventCommand(
                CreditOperationTestData.validPendingJson(),
                "redelivered-message",
                "redelivered-receipt",
                2,
                Instant.now()
        ));

        assertThat(secondResult.status()).isEqualTo(ProcessingStatus.PROCESSED);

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
        assertThat(statusHistoryCount(CreditOperationTestData.OPERATION_ID)).isEqualTo(1);

        var remainingMessages = sqsClient.receiveMessage(request -> request
                .queueUrl(queueUrl)
                .waitTimeSeconds(1)
                .maxNumberOfMessages(1)).messages();
        assertThat(remainingMessages).isEmpty();

        var transitionEventId = "4fa85f64-5717-4562-b3fc-2c963f66afa6";
        var transitionPayload = transitionJson(transitionEventId);
        sqsClient.sendMessage(request -> request
                .queueUrl(queueUrl)
                .messageGroupId(CreditOperationTestData.OPERATION_ID)
                .messageDeduplicationId(transitionEventId)
                .messageBody(transitionPayload));

        poller.poll();

        current = dynamoDbClient.getItem(request -> request
                .tableName(OPERATION_TABLE)
                .key(Map.of("PK", s("OPERATION#" + CreditOperationTestData.OPERATION_ID), "SK", s("CURRENT"))));
        var transitionHistory = dynamoDbClient.getItem(request -> request
                .tableName(OPERATION_TABLE)
                .key(Map.of("PK", s("OPERATION#" + CreditOperationTestData.OPERATION_ID), "SK", s("STATUS_HISTORY#2#" + transitionEventId))));
        assertThat(current.item().get("statusAtual").s()).isEqualTo("EM_ANALISE");
        assertThat(transitionHistory.item().get("statusNovo").s()).isEqualTo("EM_ANALISE");
        assertThat(statusHistoryCount(CreditOperationTestData.OPERATION_ID)).isEqualTo(2);

        var duplicateResult = useCase.execute(new ProcessCreditOperationEventCommand(
                transitionPayload,
                "duplicate-message",
                "duplicate-receipt",
                2,
                Instant.now()
        ));
        assertThat(duplicateResult.status()).isEqualTo(ProcessingStatus.PROCESSED);
        assertThat(statusHistoryCount(CreditOperationTestData.OPERATION_ID)).isEqualTo(2);

        var outOfOrderEventId = "5fa85f64-5717-4562-b3fc-2c963f66afa6";
        var outOfOrderPayload = outOfOrderJson(outOfOrderEventId);
        sqsClient.sendMessage(request -> request
                .queueUrl(queueUrl)
                .messageGroupId(CreditOperationTestData.OPERATION_ID)
                .messageDeduplicationId(outOfOrderEventId)
                .messageBody(outOfOrderPayload));

        poller.poll();

        current = dynamoDbClient.getItem(request -> request
                .tableName(OPERATION_TABLE)
                .key(Map.of("PK", s("OPERATION#" + CreditOperationTestData.OPERATION_ID), "SK", s("CURRENT"))));
        var rejectedProcessing = dynamoDbClient.getItem(request -> request
                .tableName(PROCESSING_TABLE)
                .key(Map.of("PK", s("EVENT#" + outOfOrderEventId), "SK", s("PROCESSING"))));
        var invalidHistory = dynamoDbClient.getItem(request -> request
                .tableName(OPERATION_TABLE)
                .key(Map.of("PK", s("OPERATION#" + CreditOperationTestData.OPERATION_ID), "SK", s("STATUS_HISTORY#2#" + outOfOrderEventId))));
        assertThat(current.item().get("statusAtual").s()).isEqualTo("EM_ANALISE");
        assertThat(rejectedProcessing.item().get("statusProcessamento").s()).isEqualTo("REJECTED_OUT_OF_ORDER");
        assertThat(invalidHistory.hasItem()).isFalse();
        assertThat(statusHistoryCount(CreditOperationTestData.OPERATION_ID)).isEqualTo(2);
    }

    @Test
    void retryableFailureDoesNotDeleteSqsMessage() throws Exception {
        var queueUrl = sqsClient.getQueueUrl(request -> request.queueName(QUEUE)).queueUrl();
        var eventId = "6fa85f64-5717-4562-b3fc-2c963f66afa6";
        var payload = CreditOperationTestData.validPendingJson().replace(CreditOperationTestData.EVENT_ID, eventId);
        sqsClient.sendMessage(request -> request
                .queueUrl(queueUrl)
                .messageGroupId(CreditOperationTestData.OPERATION_ID)
                .messageDeduplicationId(eventId)
                .messageBody(payload));

        var retryableUseCase = org.mockito.Mockito.mock(ProcessCreditOperationEventUseCase.class);
        org.mockito.Mockito.when(retryableUseCase.execute(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new ProcessCreditOperationEventResult(
                        ProcessingStatus.FAILED_RETRYABLE,
                        eventId,
                        CreditOperationTestData.CORRELATION_ID,
                        CreditOperationTestData.OPERATION_ID,
                        "message"
                ));

        new SqsCreditOperationEventPoller(
                sqsClient,
                properties,
                new ProcessCreditOperationEventConsumer(retryableUseCase, sqsClient, properties)
        ).poll();

        Thread.sleep(1500);

        var messages = sqsClient.receiveMessage(request -> request
                .queueUrl(queueUrl)
                .waitTimeSeconds(1)
                .maxNumberOfMessages(1)).messages();
        assertThat(messages).hasSize(1);
        sqsClient.deleteMessage(request -> request.queueUrl(queueUrl).receiptHandle(messages.getFirst().receiptHandle()));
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

    private long statusHistoryCount(String operationId) {
        return dynamoDbClient.query(QueryRequest.builder()
                .tableName(OPERATION_TABLE)
                .keyConditionExpression("PK = :pk AND begins_with(SK, :sk)")
                .expressionAttributeValues(Map.of(
                        ":pk", s("OPERATION#" + operationId),
                        ":sk", s("STATUS_HISTORY#")
                ))
                .build()).count();
    }

    private String transitionJson(String eventId) {
        return CreditOperationTestData.validPendingJson()
                .replace(CreditOperationTestData.EVENT_ID, eventId)
                .replace("\"status\": \"PENDENTE\"", "\"statusAnteriorEsperado\": \"PENDENTE\",\n  \"status\": \"EM_ANALISE\"")
                .replace("\"sequenciaStatus\": 1", "\"sequenciaStatus\": 2")
                .replace("\"reason\": \"Solicitacao criada\"", "\"reason\": \"Solicitacao enviada para analise\"");
    }

    private String outOfOrderJson(String eventId) {
        return CreditOperationTestData.validPendingJson()
                .replace(CreditOperationTestData.EVENT_ID, eventId)
                .replace("\"status\": \"PENDENTE\"", "\"statusAnteriorEsperado\": \"PENDENTE\",\n  \"status\": \"APROVADA\"")
                .replace("\"sequenciaStatus\": 1", "\"sequenciaStatus\": 2")
                .replace("\"reason\": \"Solicitacao criada\"", "\"reason\": \"Aprovacao fora de ordem\"");
    }
}
