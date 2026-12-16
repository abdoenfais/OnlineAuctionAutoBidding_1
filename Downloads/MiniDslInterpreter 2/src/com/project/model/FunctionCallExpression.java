package com.project.model;

import com.project.exception.UndefinedVariableException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/** Calls a BuiltInFunction with evaluated arguments, e.g. MAX(5, x + 1). */
public class FunctionCallExpression<T extends Number> extends ExpressionNode<T> {
    private final BuiltInFunction<T> function;
    private final List<Expression<T>> arguments;

    public FunctionCallExpression(BuiltInFunction<T> function, List<Expression<T>> arguments) {
        this.function = function;
        this.arguments = Collections.unmodifiableList(new ArrayList<>(arguments));
    }

    @Override
    public T evaluate(ExecutionContext<T> context) throws UndefinedVariableException {
        List<T> values = new ArrayList<>();
        for (Expression<T> argument : arguments) { // plain loop: evaluate() declares a checked exception
            values.add(argument.evaluate(context));
        }
        return function.apply(values);
    }

    @Override
    public String toText() {
        return function.getName() + "("
                + arguments.stream().map(Expression::toText).collect(Collectors.joining(", ")) + ")";
    }

    @Override
    public List<Expression<T>> children() {
        return arguments;
    }
}
