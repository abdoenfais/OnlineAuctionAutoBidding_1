package com.project.model;

import com.project.exception.UndefinedVariableException;

import java.util.function.Consumer;

/** LET name = expression - evaluates the expression and stores the result in the context. */
public class LetStatement<T extends Number> implements Statement<T> {
    private final String name;
    private final Expression<T> expression;

    public LetStatement(String name, Expression<T> expression) {
        this.name = name;
        this.expression = expression;
    }

    @Override
    public void execute(ExecutionContext<T> context, Consumer<String> output) throws UndefinedVariableException {
        context.set(name, expression.evaluate(context)); // not assigned if evaluation fails
    }

    @Override
    public String describe() {
        return "LET " + name + " = " + expression.toText();
    }

    @Override
    public int nodeCount() {
        return expression.size();
    }
}
