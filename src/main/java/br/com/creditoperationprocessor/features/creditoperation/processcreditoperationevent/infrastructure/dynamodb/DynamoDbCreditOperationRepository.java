package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.infrastructure.dynamodb;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.port.CreditOperationRepository;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationState;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatus;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatusHistory;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditType;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.ProcessingStatus;
import br.com.creditoperationprocessor.shared.config.AwsProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;

@Repository
public class DynamoDbCreditOperationRepository implements CreditOperationRepository {

    private static final String CURRENT_SK = "CURRENT";
    private static final String PROCESSING_SK = "PROCESSING";

    private final DynamoDbClient dynamoDbClient;
    private final String operationTable;
    private final String processingTable;

    public DynamoDbCreditOperationRepository(DynamoDbClient dynamoDbClient, AwsProperties properties) {
        this.dynamoDbClient = dynamoDbClient;
        this.operationTable = properties.dynamodb().creditOperationTable();
        this.processingTable = properties.dynamodb().creditOperationProcessingTable();
    }

    @Override
    public Optional<CreditOperationState> findCurrent(String idOperacao) {
        var response = dynamoDbClient.getItem(GetItemRequest.builder()
                .tableName(operationTable)
                .key(Map.of("PK", s(operationPk(idOperacao)), "SK", s(CURRENT_SK)))
                .consistentRead(true)
                .build());

        if (!response.hasItem()) {
            return Optional.empty();
        }

        return Optional.of(toState(response.item()));
    }

    @Override
    public Optional<CreditOperationProcessingRecord> findProcessing(String eventId) {
        var response = dynamoDbClient.getItem(GetItemRequest.builder()
                .tableName(processingTable)
                .key(Map.of("PK", s(eventPk(eventId)), "SK", s(PROCESSING_SK)))
                .consistentRead(true)
                .build());

        if (!response.hasItem()) {
            return Optional.empty();
        }

        return Optional.of(toProcessing(response.item()));
    }

    @Override
    public void persistPendingEvent(
            CreditOperationState state,
            CreditOperationStatusHistory history,
            CreditOperationProcessingRecord processingRecord
    ) {
        dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder()
                .transactItems(
                        TransactWriteItem.builder().put(Put.builder()
                                .tableName(operationTable)
                                .item(stateItem(state))
                                .conditionExpression("attribute_not_exists(PK)")
                                .build()).build(),
                        TransactWriteItem.builder().put(Put.builder()
                                .tableName(operationTable)
                                .item(historyItem(history))
                                .conditionExpression("attribute_not_exists(PK)")
                                .build()).build(),
                        TransactWriteItem.builder().put(Put.builder()
                                .tableName(processingTable)
                                .item(processingItem(processingRecord))
                                .conditionExpression("attribute_not_exists(PK)")
                                .build()).build()
                )
                .build());
    }

    @Override
    public void persistStatusTransition(
            CreditOperationState previousState,
            CreditOperationState nextState,
            CreditOperationStatusHistory history,
            CreditOperationProcessingRecord processingRecord
    ) {
        var values = new HashMap<String, AttributeValue>();
        values.put(":expectedStatus", s(previousState.statusAtual().name()));
        values.put(":expectedSequence", n(previousState.ultimaSequenciaStatus()));
        values.put(":newStatus", s(nextState.statusAtual().name()));
        values.put(":newSequence", n(nextState.ultimaSequenciaStatus()));
        values.put(":eventId", s(nextState.ultimoEventId()));
        values.put(":updatedAt", s(nextState.updatedAt().toString()));
        values.put(":true", AttributeValue.builder().bool(true).build());

        dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder()
                .transactItems(
                        TransactWriteItem.builder().update(Update.builder()
                                .tableName(operationTable)
                                .key(Map.of("PK", s(operationPk(nextState.idOperacao())), "SK", s(CURRENT_SK)))
                                .updateExpression("SET statusAtual = :newStatus, ultimaSequenciaStatus = :newSequence, ultimoEventId = :eventId, updatedAt = :updatedAt, passouPorPendente = :true")
                                .conditionExpression("attribute_exists(PK) AND statusAtual = :expectedStatus AND ultimaSequenciaStatus = :expectedSequence AND passouPorPendente = :true")
                                .expressionAttributeValues(values)
                                .build()).build(),
                        TransactWriteItem.builder().put(Put.builder()
                                .tableName(operationTable)
                                .item(historyItem(history))
                                .conditionExpression("attribute_not_exists(PK)")
                                .build()).build(),
                        TransactWriteItem.builder().put(Put.builder()
                                .tableName(processingTable)
                                .item(processingItem(processingRecord))
                                .conditionExpression("attribute_not_exists(PK)")
                                .build()).build()
                )
                .build());
    }

    @Override
    public void persistRejectedProcessing(CreditOperationProcessingRecord processingRecord) {
        try {
            putOrReplaceRetryableProcessing(processingRecord);
        } catch (ConditionalCheckFailedException ignored) {
            // Duplicate events are final records and must not mutate state.
        }
    }

    @Override
    public void persistRetryableFailure(CreditOperationProcessingRecord processingRecord) {
        var values = processingUpdateValues(processingRecord);
        values.put(":retryableStatus", s(ProcessingStatus.FAILED_RETRYABLE.name()));
        var names = processingAttributeNames();
        dynamoDbClient.updateItem(UpdateItemRequest.builder()
                .tableName(processingTable)
                .key(Map.of("PK", s(eventPk(processingRecord.eventId())), "SK", s(PROCESSING_SK)))
                .updateExpression(processingUpdateExpression())
                .conditionExpression("attribute_not_exists(PK) OR #status = :retryableStatus")
                .expressionAttributeNames(names)
                .expressionAttributeValues(values)
                .build());
    }

    private void putOrReplaceRetryableProcessing(CreditOperationProcessingRecord processingRecord) {
        var values = processingUpdateValues(processingRecord);
        values.put(":retryableStatus", s(ProcessingStatus.FAILED_RETRYABLE.name()));
        var names = processingAttributeNames();
        dynamoDbClient.updateItem(UpdateItemRequest.builder()
                .tableName(processingTable)
                .key(Map.of("PK", s(eventPk(processingRecord.eventId())), "SK", s(PROCESSING_SK)))
                .updateExpression(processingUpdateExpression())
                .conditionExpression("attribute_not_exists(PK) OR #status = :retryableStatus")
                .expressionAttributeNames(names)
                .expressionAttributeValues(values)
                .build());
    }

    private Map<String, AttributeValue> processingUpdateValues(CreditOperationProcessingRecord processingRecord) {
        var values = new HashMap<String, AttributeValue>();
        values.put(":eventId", s(processingRecord.eventId()));
        values.put(":correlationId", s(processingRecord.correlationId()));
        values.put(":idOperacao", s(processingRecord.idOperacao()));
        values.put(":idCliente", s(processingRecord.idCliente()));
        values.put(":messageId", sOrEmpty(processingRecord.messageId()));
        values.put(":status", s(processingRecord.statusProcessamento().name()));
        values.put(":receivedAt", s(processingRecord.receivedAt().toString()));
        values.put(":startedAt", s(processingRecord.processingStartedAt().toString()));
        values.put(":finishedAt", s(processingRecord.processingFinishedAt().toString()));
        values.put(":durationMs", n(processingRecord.processingDurationMs()));
        values.put(":attempt", n(processingRecord.attempt()));
        values.put(":failureReason", sOrEmpty(processingRecord.failureReason()));
        values.put(":rejectionReason", sOrEmpty(processingRecord.rejectionReason()));
        values.put(":payloadHash", s(processingRecord.payloadHash()));
        values.put(":source", s(processingRecord.source()));
        values.put(":expiresAt", n(processingRecord.expiresAt()));
        return values;
    }

    private String processingUpdateExpression() {
        return "SET eventId = :eventId, correlationId = :correlationId, idOperacao = :idOperacao, idCliente = :idCliente, messageId = :messageId, #status = :status, receivedAt = :receivedAt, processingStartedAt = :startedAt, processingFinishedAt = :finishedAt, processingDurationMs = :durationMs, attempt = :attempt, failureReason = :failureReason, rejectionReason = :rejectionReason, payloadHash = :payloadHash, #source = :source, expiresAt = :expiresAt";
    }

    private Map<String, String> processingAttributeNames() {
        return Map.of(
                "#status", "statusProcessamento",
                "#source", "source"
        );
    }

    private CreditOperationState toState(Map<String, AttributeValue> item) {
        return new CreditOperationState(
                item.get("idOperacao").s(),
                item.get("idCliente").s(),
                item.get("idConta").s(),
                CreditType.valueOf(item.get("tipoCredito").s()),
                new BigDecimal(item.get("valorSolicitadoAmount").n()),
                item.get("valorSolicitadoCurrency").s(),
                LocalDate.parse(item.get("dataSolicitacao").s()),
                CreditOperationStatus.valueOf(item.get("statusAtual").s()),
                Long.parseLong(item.get("ultimaSequenciaStatus").n()),
                item.get("ultimoEventId").s(),
                Instant.parse(item.get("createdAt").s()),
                Instant.parse(item.get("updatedAt").s()),
                item.get("passouPorPendente").bool()
        );
    }

    private CreditOperationProcessingRecord toProcessing(Map<String, AttributeValue> item) {
        return new CreditOperationProcessingRecord(
                item.get("eventId").s(),
                item.get("correlationId").s(),
                item.get("idOperacao").s(),
                item.get("idCliente").s(),
                nullableString(item, "messageId"),
                ProcessingStatus.valueOf(item.get("statusProcessamento").s()),
                Instant.parse(item.get("receivedAt").s()),
                Instant.parse(item.get("processingStartedAt").s()),
                Instant.parse(item.get("processingFinishedAt").s()),
                Long.parseLong(item.get("processingDurationMs").n()),
                Integer.parseInt(item.get("attempt").n()),
                nullableString(item, "failureReason"),
                nullableString(item, "rejectionReason"),
                item.get("payloadHash").s(),
                item.get("source").s(),
                Long.parseLong(item.get("expiresAt").n())
        );
    }

    private Map<String, AttributeValue> stateItem(CreditOperationState state) {
        var item = base(operationPk(state.idOperacao()), CURRENT_SK);
        item.put("idOperacao", s(state.idOperacao()));
        item.put("idCliente", s(state.idCliente()));
        item.put("idConta", s(state.idConta()));
        item.put("tipoCredito", s(state.tipoCredito().name()));
        item.put("valorSolicitadoAmount", n(state.valorSolicitadoAmount()));
        item.put("valorSolicitadoCurrency", s(state.valorSolicitadoCurrency()));
        item.put("dataSolicitacao", s(state.dataSolicitacao().toString()));
        item.put("statusAtual", s(state.statusAtual().name()));
        item.put("ultimaSequenciaStatus", n(state.ultimaSequenciaStatus()));
        item.put("ultimoEventId", s(state.ultimoEventId()));
        item.put("createdAt", s(state.createdAt().toString()));
        item.put("updatedAt", s(state.updatedAt().toString()));
        item.put("passouPorPendente", AttributeValue.builder().bool(state.passouPorPendente()).build());
        return item;
    }

    private Map<String, AttributeValue> historyItem(CreditOperationStatusHistory history) {
        var item = base(operationPk(history.idOperacao()), "STATUS_HISTORY#" + history.sequenciaStatus() + "#" + history.eventId());
        item.put("idOperacao", s(history.idOperacao()));
        item.put("eventId", s(history.eventId()));
        item.put("correlationId", s(history.correlationId()));
        putNullable(item, "statusAnterior", history.statusAnterior() == null ? null : history.statusAnterior().name());
        item.put("statusNovo", s(history.statusNovo().name()));
        item.put("sequenciaStatus", n(history.sequenciaStatus()));
        item.put("occurredAt", s(history.occurredAt().toString()));
        item.put("processedAt", s(history.processedAt().toString()));
        item.put("source", s(history.source()));
        putNullable(item, "reason", history.reason());
        return item;
    }

    private Map<String, AttributeValue> processingItem(CreditOperationProcessingRecord processing) {
        var item = base(eventPk(processing.eventId()), PROCESSING_SK);
        item.put("eventId", s(processing.eventId()));
        item.put("correlationId", s(processing.correlationId()));
        item.put("idOperacao", s(processing.idOperacao()));
        item.put("idCliente", s(processing.idCliente()));
        putNullable(item, "messageId", processing.messageId());
        item.put("statusProcessamento", s(processing.statusProcessamento().name()));
        item.put("receivedAt", s(processing.receivedAt().toString()));
        item.put("processingStartedAt", s(processing.processingStartedAt().toString()));
        item.put("processingFinishedAt", s(processing.processingFinishedAt().toString()));
        item.put("processingDurationMs", n(processing.processingDurationMs()));
        item.put("attempt", n(processing.attempt()));
        putNullable(item, "failureReason", processing.failureReason());
        putNullable(item, "rejectionReason", processing.rejectionReason());
        item.put("payloadHash", s(processing.payloadHash()));
        item.put("source", s(processing.source()));
        item.put("expiresAt", n(processing.expiresAt()));
        return item;
    }

    private Map<String, AttributeValue> base(String pk, String sk) {
        var item = new HashMap<String, AttributeValue>();
        item.put("PK", s(pk));
        item.put("SK", s(sk));
        return item;
    }

    private static String operationPk(String idOperacao) {
        return "OPERATION#" + idOperacao;
    }

    private static String eventPk(String eventId) {
        return "EVENT#" + eventId;
    }

    private static AttributeValue s(String value) {
        return AttributeValue.builder().s(value).build();
    }

    private static AttributeValue sOrEmpty(String value) {
        return AttributeValue.builder().s(value == null ? "" : value).build();
    }

    private static AttributeValue n(Number value) {
        return AttributeValue.builder().n(value.toString()).build();
    }

    private static void putNullable(Map<String, AttributeValue> item, String key, String value) {
        if (value != null) {
            item.put(key, s(value));
        }
    }

    private static String nullableString(Map<String, AttributeValue> item, String key) {
        return item.containsKey(key) ? item.get(key).s() : null;
    }
}
