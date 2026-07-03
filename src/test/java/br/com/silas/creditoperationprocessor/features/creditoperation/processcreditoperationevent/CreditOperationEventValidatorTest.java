package br.com.silas.creditoperationprocessor.features.creditoperation.processcreditoperationevent;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.silas.creditoperationprocessor.shared.exception.InvalidEventException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

class CreditOperationEventValidatorTest {

    private final CreditOperationEventValidator validator = new CreditOperationEventValidator(
            new ObjectMapper().registerModule(new JavaTimeModule()),
            Validation.buildDefaultValidatorFactory().getValidator()
    );

    @Test
    void rejectsInvalidContract() {
        var invalidJson = """
                {
                  "schemaVersion": "1.0",
                  "eventId": "not-a-uuid",
                  "correlationId": "8bc3f1a0-1e2b-4b8e-8e21-2b7a9a2a0001",
                  "idOperacao": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
                  "idCliente": "cliente-123",
                  "idConta": "conta-456",
                  "tipoCredito": "IMOBILIARIO",
                  "valorSolicitado": { "amount": "350000.00", "currency": "BRL" },
                  "dataSolicitacao": "2026-07-03",
                  "status": "PENDENTE",
                  "sequenciaStatus": 1,
                  "occurredAt": "2026-07-03T10:30:00Z",
                  "source": "credit-origin-system"
                }
                """;

        assertThatThrownBy(() -> validator.parseAndValidate(invalidJson))
                .isInstanceOf(InvalidEventException.class);
    }
}
