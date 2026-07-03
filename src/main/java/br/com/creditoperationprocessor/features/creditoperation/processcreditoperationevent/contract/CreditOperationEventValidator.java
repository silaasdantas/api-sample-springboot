package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.contract;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatus;
import br.com.creditoperationprocessor.shared.exception.InvalidEventException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
import java.io.IOException;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class CreditOperationEventValidator {

    private final ObjectMapper objectMapper;
    private final Validator validator;

    public CreditOperationEventValidator(ObjectMapper objectMapper, Validator validator) {
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    public CreditOperationEvent parseAndValidate(String rawPayload) {
        var event = parse(rawPayload);
        validate(event);
        return event;
    }

    public CreditOperationEvent parse(String rawPayload) {
        try {
            return objectMapper.readValue(rawPayload, CreditOperationEvent.class);
        } catch (IOException exception) {
            throw new InvalidEventException("Invalid event JSON");
        }
    }

    public void validate(CreditOperationEvent event) {
        var violations = validator.validate(event);
        if (!violations.isEmpty()) {
            throw new InvalidEventException("Invalid event contract");
        }
        validateUuid(event.eventId(), "eventId");
        validateUuid(event.correlationId(), "correlationId");
        validateUuid(event.idOperacao(), "idOperacao");
        if (!"BRL".equals(event.valorSolicitado().currency())) {
            throw new InvalidEventException("valorSolicitado.currency must be BRL");
        }
        if (event.status() != CreditOperationStatus.PENDENTE && event.statusAnteriorEsperado() == null) {
            throw new InvalidEventException("statusAnteriorEsperado is required for non-PENDENTE events");
        }
    }

    private void validateUuid(String value, String field) {
        try {
            UUID.fromString(value);
        } catch (RuntimeException exception) {
            throw new InvalidEventException(field + " must be a valid UUID");
        }
    }
}
