package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.testsupport.CreditOperationTestData;
import br.com.creditoperationprocessor.shared.exception.InvalidEventException;
import br.com.creditoperationprocessor.shared.exception.OutOfOrderEventException;
import org.junit.jupiter.api.Test;

class CreditOperationStatusTransitionPolicyTest {

    private final CreditOperationStatusTransitionPolicy policy = new CreditOperationStatusTransitionPolicy();

    @Test
    void acceptsValidTransition() {
        var current = CreditOperationTestData.current(CreditOperationStatus.PENDENTE, 1, true);
        var event = CreditOperationTestData.event(CreditOperationStatus.PENDENTE, CreditOperationStatus.EM_ANALISE, 2);

        assertThatCode(() -> policy.validateTransition(current, event)).doesNotThrowAnyException();
    }

    @Test
    void rejectsInvalidTransition() {
        var current = CreditOperationTestData.current(CreditOperationStatus.PENDENTE, 1, true);
        var event = CreditOperationTestData.event(CreditOperationStatus.PENDENTE, CreditOperationStatus.APROVADA, 2);

        assertThatThrownBy(() -> policy.validateTransition(current, event))
                .isInstanceOf(InvalidEventException.class);
    }

    @Test
    void rejectsFinalStatusChange() {
        var current = CreditOperationTestData.current(CreditOperationStatus.APROVADA, 3, true);
        var event = CreditOperationTestData.event(CreditOperationStatus.APROVADA, CreditOperationStatus.CANCELADA, 4);

        assertThatThrownBy(() -> policy.validateTransition(current, event))
                .isInstanceOf(InvalidEventException.class);
    }

    @Test
    void rejectsStatusWithoutPreviousPending() {
        var event = CreditOperationTestData.event(null, CreditOperationStatus.EM_ANALISE, 1);

        assertThatThrownBy(() -> policy.validateNewOperation(event))
                .isInstanceOf(OutOfOrderEventException.class);
    }

    @Test
    void rejectsOutOfOrderEvent() {
        var current = CreditOperationTestData.current(CreditOperationStatus.EM_ANALISE, 2, true);
        var event = CreditOperationTestData.event(CreditOperationStatus.PENDENTE, CreditOperationStatus.APROVADA, 2);

        assertThatThrownBy(() -> policy.validateTransition(current, event))
                .isInstanceOf(OutOfOrderEventException.class);
    }
}
