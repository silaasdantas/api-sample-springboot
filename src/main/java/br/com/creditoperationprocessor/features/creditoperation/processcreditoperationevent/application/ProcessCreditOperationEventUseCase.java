package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application.port.CreditOperationRepository;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.contract.CreditOperationEvent;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.contract.CreditOperationEventValidator;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatus;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatusTransitionPolicy;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.ProcessingStatus;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.infrastructure.dynamodb.CreditOperationProcessingRecord;
import br.com.creditoperationprocessor.shared.exception.InvalidEventException;
import br.com.creditoperationprocessor.shared.exception.OutOfOrderEventException;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class ProcessCreditOperationEventUseCase {

    private final CreditOperationEventValidator validator;
    private final CreditOperationStatusTransitionPolicy transitionPolicy;
    private final CreditOperationRepository repository;
    private final CreditOperationEventMapper mapper;

    public ProcessCreditOperationEventUseCase(
            CreditOperationEventValidator validator,
            CreditOperationStatusTransitionPolicy transitionPolicy,
            CreditOperationRepository repository
    ) {
        this.validator = validator;
        this.transitionPolicy = transitionPolicy;
        this.repository = repository;
        this.mapper = new CreditOperationEventMapper();
    }

    public ProcessingStatus execute(ProcessCreditOperationEventCommand command) {
        var startedAt = Instant.now();
        CreditOperationEvent event;

        try {
            event = validator.parseAndValidate(command.rawPayload());
        } catch (InvalidEventException exception) {
            return ProcessingStatus.REJECTED_INVALID_CONTRACT;
        }

        var existingProcessing = repository.findProcessing(event.eventId());
        if (existingProcessing.isPresent() && existingProcessing.get().statusProcessamento().isFinal()) {
            return existingProcessing.get().statusProcessamento();
        }

        try {
            var current = repository.findCurrent(event.idOperacao());
            var now = Instant.now();
            var processing = processingRecord(command, event, ProcessingStatus.PROCESSED, startedAt, now, null, null);

            if (event.status() == CreditOperationStatus.PENDENTE) {
                transitionPolicy.validateNewOperation(event);
                var state = mapper.newState(event, now);
                var history = mapper.history(event, null, now);
                repository.persistPendingEvent(state, history, processing);
                return ProcessingStatus.PROCESSED;
            }

            var currentState = current.orElseThrow(() -> new OutOfOrderEventException("Current state not found"));
            transitionPolicy.validateTransition(currentState, event);
            var nextState = mapper.nextState(currentState, event, now);
            var history = mapper.history(event, currentState.statusAtual(), now);
            repository.persistStatusTransition(currentState, nextState, history, processing);
            return ProcessingStatus.PROCESSED;
        } catch (OutOfOrderEventException exception) {
            persistRejection(command, event, ProcessingStatus.REJECTED_OUT_OF_ORDER, startedAt, exception.getMessage());
            return ProcessingStatus.REJECTED_OUT_OF_ORDER;
        } catch (InvalidEventException exception) {
            persistRejection(command, event, ProcessingStatus.REJECTED_INVALID_TRANSITION, startedAt, exception.getMessage());
            return ProcessingStatus.REJECTED_INVALID_TRANSITION;
        }
    }

    private void persistRejection(
            ProcessCreditOperationEventCommand command,
            CreditOperationEvent event,
            ProcessingStatus status,
            Instant startedAt,
            String reason
    ) {
        repository.persistRejectedProcessing(processingRecord(command, event, status, startedAt, Instant.now(), null, reason));
    }

    private CreditOperationProcessingRecord processingRecord(
            ProcessCreditOperationEventCommand command,
            CreditOperationEvent event,
            ProcessingStatus status,
            Instant startedAt,
            Instant finishedAt,
            String failureReason,
            String rejectionReason
    ) {
        return new CreditOperationProcessingRecord(
                event.eventId(),
                event.correlationId(),
                event.idOperacao(),
                event.idCliente(),
                command.messageId(),
                status,
                command.receivedAt(),
                startedAt,
                finishedAt,
                Duration.between(startedAt, finishedAt).toMillis(),
                Math.max(command.attempt(), 1),
                failureReason,
                rejectionReason,
                mapper.payloadHash(command.rawPayload()),
                event.source(),
                finishedAt.plus(Duration.ofDays(7)).getEpochSecond()
        );
    }
}
