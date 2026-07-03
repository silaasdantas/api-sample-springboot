package br.com.silas.creditoperationprocessor.shared.exception;

public class OutOfOrderEventException extends BusinessException {

    public OutOfOrderEventException(String message) {
        super(message);
    }
}
