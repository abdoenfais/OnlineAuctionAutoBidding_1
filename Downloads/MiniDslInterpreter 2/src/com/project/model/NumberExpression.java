package com.project.model;

/** A literal value, e.g. 42 or 3.14. */
public class NumberExpression<T extends Number> extends ExpressionNode<T> {
    private final T value;

    public NumberExpression(T value) {
        this.value = value;
    }

    @Override
    public T evaluate(ExecutionContext<T> context) {
        return value;
    }

    @Override
    public String toText() {
        return String.valueOf(value);
    }
}
