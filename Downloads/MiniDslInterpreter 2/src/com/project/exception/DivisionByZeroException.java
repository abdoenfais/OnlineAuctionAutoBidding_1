package com.project.exception;

/** Unchecked: division or modulo by zero. */
public class DivisionByZeroException extends DslRuntimeException {
    private static final long serialVersionUID = 1L;

    public DivisionByZeroException(String operator) {
        super("Division by zero (operator '" + operator + "')");
    }
}
