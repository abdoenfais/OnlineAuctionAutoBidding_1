package com.project.model;

import com.project.exception.UndefinedVariableException;

import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;

/** Prefix operation such as -x. The behaviour is a lambda supplied by the language definition. */
public class UnaryOperationExpression<T extends Number> extends ExpressionNode<T> {
    private final String symbol;
    private final Expression<T> operand;
    private final UnaryOperator<T> operation;

    public UnaryOperationExpression(String symbol, Expression<T> operand, UnaryOperator<T> operation) {
        this.symbol = symbol;
        this.operand = operand;
        this.operation = operation;
    }

    @Override
    public T evaluate(ExecutionContext<T> context) throws UndefinedVariableException {
        return operation.apply(operand.evaluate(context));
    }

    @Override
    public String toText() {
        return "(" + symbol + operand.toText() + ")";
    }

    @Override
    public List<Expression<T>> children() {
        return Collections.singletonList(operand);
    }
}
