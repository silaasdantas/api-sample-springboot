package br.com.creditoperationprocessor.features.creditoperation.processcreditoperationevent.domain;

public enum CreditOperationStatus {
    PENDENTE,
    EM_ANALISE,
    APROVADA,
    REPROVADA,
    CANCELADA;

    public boolean isFinal() {
        return this == APROVADA || this == REPROVADA || this == CANCELADA;
    }
}
