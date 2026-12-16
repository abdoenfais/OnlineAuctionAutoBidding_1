package com.project.engine;

import java.util.function.BinaryOperator;

/** One infix operator: its symbol, binding strength, associativity and behaviour (a lambda). Immutable. */
public final class OperatorDefinition<T extends Number> {
    private final String symbol;
    private final int precedence;
    private final boolean rightAssociative;
    private final BinaryOperator<T> operation;

    OperatorDefinition(String symbol, int precedence, boolean rightAssociative, BinaryOperator<T> operation) {
        this.symbol = symbol;
        this.precedence = precedence;
        this.rightAssociative = rightAssociative;
        this.operation = operation;
    }

    public String getSymbol() {
        return symbol;
    }

    /** Higher binds tighter (comparison 1, + - 2, * / % 3, ^ 4). */
    public int getPrecedence() {
        return precedence;
    }

    public boolean isRightAssociative() {
        return rightAssociative;
    }

    public BinaryOperator<T> getOperation() {
        return operation;
    }
}
