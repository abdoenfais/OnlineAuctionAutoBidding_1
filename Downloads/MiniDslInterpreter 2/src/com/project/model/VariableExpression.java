package com.project.model;

import com.project.exception.UndefinedVariableException;

/** Reads a variable from the execution context. */
public class VariableExpression<T extends Number> extends ExpressionNode<T> {
    private final String name;

    public VariableExpression(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public T evaluate(ExecutionContext<T> context) throws UndefinedVariableException {
        return context.get(name);
    }

    @Override
    public String toText() {
        return name;
    }
}
