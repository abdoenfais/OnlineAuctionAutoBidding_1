package com.project.model;

import com.project.exception.UndefinedVariableException;

import java.util.List;

/**
 * Core abstraction of the language: anything that can be evaluated to a value of type T.
 * Numbers, variables, operations, function calls and conditionals are all Expressions, so the
 * interpreter evaluates a whole tree through this interface only (dynamic binding).
 */
public interface Expression<T extends Number> {

    T evaluate(ExecutionContext<T> context) throws UndefinedVariableException;

    /** Readable infix form, used in diagnostics. */
    String toText();

    /** Direct sub-expressions (empty for leaves). */
    List<Expression<T>> children();

    /** Number of nodes of the tree rooted here. */
    default int size() {
        return 1 + children().stream().mapToInt(Expression::size).sum();
    }
}
