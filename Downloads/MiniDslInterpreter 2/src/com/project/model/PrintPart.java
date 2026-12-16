package com.project.model;

import com.project.exception.UndefinedVariableException;

/** One comma-separated item of a PRINT statement: a string literal or a formatted expression value. */
@FunctionalInterface
public interface PrintPart<T extends Number> {
    String render(ExecutionContext<T> context) throws UndefinedVariableException;
}
