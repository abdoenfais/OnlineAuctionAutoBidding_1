package com.project.exception;

/**
 * Base class of the UNCHECKED errors raised while a program runs. They are unchecked on purpose: they are
 * thrown from inside lambdas (BinaryOperator, Function ...) whose signatures cannot declare checked exceptions.
 */
public class DslRuntimeException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public DslRuntimeException(String message) {
        super(message);
    }

    public DslRuntimeException(String message, Throwable cause) {
        super(message, cause);
    }
}
