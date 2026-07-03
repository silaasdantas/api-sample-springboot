package br.com.silas.creditoperationprocessor.features.creditoperation.processcreditoperationevent;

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
