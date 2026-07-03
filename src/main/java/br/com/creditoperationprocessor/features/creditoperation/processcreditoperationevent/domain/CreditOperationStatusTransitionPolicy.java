package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.contract.CreditOperationEvent;
import br.com.creditoperationprocessor.shared.exception.InvalidEventException;
import br.com.creditoperationprocessor.shared.exception.OutOfOrderEventException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class CreditOperationStatusTransitionPolicy {

    private final Map<CreditOperationStatus, Set<CreditOperationStatus>> transitions = new EnumMap<>(CreditOperationStatus.class);

    public CreditOperationStatusTransitionPolicy() {
        transitions.put(CreditOperationStatus.PENDENTE, EnumSet.of(CreditOperationStatus.EM_ANALISE, CreditOperationStatus.CANCELADA));
        transitions.put(CreditOperationStatus.EM_ANALISE, EnumSet.of(CreditOperationStatus.APROVADA, CreditOperationStatus.REPROVADA, CreditOperationStatus.CANCELADA));
        transitions.put(CreditOperationStatus.APROVADA, EnumSet.noneOf(CreditOperationStatus.class));
        transitions.put(CreditOperationStatus.REPROVADA, EnumSet.noneOf(CreditOperationStatus.class));
        transitions.put(CreditOperationStatus.CANCELADA, EnumSet.noneOf(CreditOperationStatus.class));
    }

    public void validateNewOperation(CreditOperationEvent event) {
        if (event.status() != CreditOperationStatus.PENDENTE) {
            throw new OutOfOrderEventException("First event for an operation must be PENDENTE");
        }
    }

    public void validateTransition(CreditOperationState current, CreditOperationEvent event) {
        if (!current.passouPorPendente()) {
            throw new OutOfOrderEventException("Operation did not pass through PENDENTE");
        }
        if (event.statusAnteriorEsperado() == null) {
            throw new InvalidEventException("statusAnteriorEsperado is required for non-PENDENTE events");
        }
        if (current.statusAtual() != event.statusAnteriorEsperado()) {
            throw new OutOfOrderEventException("Expected previous status does not match current status");
        }
        if (event.sequenciaStatus() <= current.ultimaSequenciaStatus()) {
            throw new OutOfOrderEventException("Event sequence is not greater than current sequence");
        }
        if (current.statusAtual().isFinal()) {
            throw new InvalidEventException("Final status cannot transition");
        }
        if (!transitions.getOrDefault(current.statusAtual(), Set.of()).contains(event.status())) {
            throw new InvalidEventException("Invalid status transition");
        }
    }
}
