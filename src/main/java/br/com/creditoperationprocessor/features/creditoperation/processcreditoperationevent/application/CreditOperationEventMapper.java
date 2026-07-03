package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.application;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.contract.CreditOperationEvent;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationState;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatus;
import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain.CreditOperationStatusHistory;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

public class CreditOperationEventMapper {

    CreditOperationState newState(CreditOperationEvent event, Instant now) {
        return new CreditOperationState(
                event.idOperacao(),
                event.idCliente(),
                event.idConta(),
                event.tipoCredito(),
                event.valorSolicitado().amount(),
                event.valorSolicitado().currency(),
                event.dataSolicitacao(),
                event.status(),
                event.sequenciaStatus(),
                event.eventId(),
                now,
                now,
                event.status() == CreditOperationStatus.PENDENTE
        );
    }

    CreditOperationState nextState(CreditOperationState current, CreditOperationEvent event, Instant now) {
        return new CreditOperationState(
                current.idOperacao(),
                current.idCliente(),
                current.idConta(),
                current.tipoCredito(),
                current.valorSolicitadoAmount(),
                current.valorSolicitadoCurrency(),
                current.dataSolicitacao(),
                event.status(),
                event.sequenciaStatus(),
                event.eventId(),
                current.createdAt(),
                now,
                current.passouPorPendente() || event.status() == CreditOperationStatus.PENDENTE
        );
    }

    CreditOperationStatusHistory history(CreditOperationEvent event, CreditOperationStatus previousStatus, Instant now) {
        return new CreditOperationStatusHistory(
                event.idOperacao(),
                event.eventId(),
                event.correlationId(),
                previousStatus,
                event.status(),
                event.sequenciaStatus(),
                event.occurredAt(),
                now,
                event.source(),
                event.reason()
        );
    }

    String payloadHash(String rawPayload) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(rawPayload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
