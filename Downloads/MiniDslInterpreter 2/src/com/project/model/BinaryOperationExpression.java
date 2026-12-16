package com.project.model;

import com.project.exception.UndefinedVariableException;

import java.util.Arrays;
import java.util.List;
import java.util.function.BinaryOperator;

/** Infix operation (+ - * / % ^ and comparisons). The behaviour is a BinaryOperator lambda. */
public class BinaryOperationExpression<T extends Number> extends ExpressionNode<T> {
    private final String symbol;
    private final Expression<T> left;
    private final Expression<T> right;
    private final BinaryOperator<T> operation;

    public BinaryOperationExpression(String symbol, Expression<T> left, Expression<T> right,
                                     BinaryOperator<T> operation) {
        this.symbol = symbol;
        this.left = left;
        this.right = right;
        this.operation = operation;
    }

    @Override
    public T evaluate(ExecutionContext<T> context) throws UndefinedVariableException {
        T leftValue = left.evaluate(context);
        T rightValue = right.evaluate(context);
        return operation.apply(leftValue, rightValue);
    }

    @Override
    public String toText() {
        return "(" + left.toText() + " " + symbol + " " + right.toText() + ")";
    }

    @Override
    public List<Expression<T>> children() {
        return Arrays.asList(left, right);
    }
}
