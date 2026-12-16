package com.project.exception;

/** Unchecked: a function received a value outside its mathematical domain (e.g. SQRT of a negative). */
public class MathDomainException extends DslRuntimeException {
    private static final long serialVersionUID = 1L;

    public MathDomainException(String function, String reason) {
        super(function + ": " + reason);
    }
}
