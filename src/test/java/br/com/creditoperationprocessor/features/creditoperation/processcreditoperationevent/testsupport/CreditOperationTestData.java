package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.testsupport;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.contract.CreditOperationEvent;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationState;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatus;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditType;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.MoneyValue;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

public final class CreditOperationTestData {

    public static final String EVENT_ID = "3fa85f64-5717-4562-b3fc-2c963f66afa6";
    public static final String CORRELATION_ID = "8bc3f1a0-1e2b-4b8e-8e21-2b7a9a2a0001";
    public static final String OPERATION_ID = "f47ac10b-58cc-4372-a567-0e02b2c3d479";

    private CreditOperationTestData() {
    }

    public static CreditOperationEvent event(CreditOperationStatus previous, CreditOperationStatus status, long sequence) {
        return new CreditOperationEvent(
                "1.0",
                EVENT_ID,
                CORRELATION_ID,
                OPERATION_ID,
                "cliente-123",
                "conta-456",
                CreditType.IMOBILIARIO,
                new MoneyValue(new java.math.BigDecimal("350000.00"), "BRL"),
                LocalDate.parse("2026-07-03"),
                previous,
                status,
                sequence,
                Instant.parse("2026-07-03T10:30:00Z"),
                "credit-origin-system",
                "Solicitacao enviada para analise",
                Map.of()
        );
    }

    public static CreditOperationState current(CreditOperationStatus status, long sequence, boolean passouPorPendente) {
        return new CreditOperationState(
                OPERATION_ID,
                "cliente-123",
                "conta-456",
                CreditType.IMOBILIARIO,
                new java.math.BigDecimal("350000.00"),
                "BRL",
                LocalDate.parse("2026-07-03"),
                status,
                sequence,
                "previous-event",
                Instant.parse("2026-07-03T10:00:00Z"),
                Instant.parse("2026-07-03T10:00:00Z"),
                passouPorPendente
        );
    }

    public static String validPendingJson() {
        return """
                {
                  "schemaVersion": "1.0",
                  "eventId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                  "correlationId": "8bc3f1a0-1e2b-4b8e-8e21-2b7a9a2a0001",
                  "idOperacao": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
                  "idCliente": "cliente-123",
                  "idConta": "conta-456",
                  "tipoCredito": "IMOBILIARIO",
                  "valorSolicitado": {
                    "amount": "350000.00",
                    "currency": "BRL"
                  },
                  "dataSolicitacao": "2026-07-03",
                  "status": "PENDENTE",
                  "sequenciaStatus": 1,
                  "occurredAt": "2026-07-03T10:30:00Z",
                  "source": "credit-origin-system",
                  "reason": "Solicitacao criada",
                  "metadata": {}
                }
                """;
    }
}
