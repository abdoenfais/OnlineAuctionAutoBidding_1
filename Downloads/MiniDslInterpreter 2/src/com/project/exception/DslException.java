package com.project.exception;

/** Base class of every CHECKED error of the mini language (the compiler forces callers to handle it). */
public class DslException extends Exception {
    private static final long serialVersionUID = 1L;

    public DslException(String message) {
        super(message);
    }

    public DslException(String message, Throwable cause) {
        super(message, cause);
    }
}
