package br.com.creditoperationprocessor.shared.exception;

public class OutOfOrderEventException extends BusinessException {

    public OutOfOrderEventException(String message) {
        super(message);
    }
}
