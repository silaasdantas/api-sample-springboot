package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record CreditOperationState(
        String idOperacao,
        String idCliente,
        String idConta,
        CreditType tipoCredito,
        BigDecimal valorSolicitadoAmount,
        String valorSolicitadoCurrency,
        LocalDate dataSolicitacao,
        CreditOperationStatus statusAtual,
        long ultimaSequenciaStatus,
        String ultimoEventId,
        Instant createdAt,
        Instant updatedAt,
        boolean passouPorPendente
) {
}
