package com.project.model;

import com.project.exception.UndefinedVariableException;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * IF condition THEN a ELSE b. Only the selected branch is evaluated, so the other branch may
 * safely contain e.g. a division by zero. "Truth" of a T value is decided by a Predicate lambda.
 */
public class ConditionalExpression<T extends Number> extends ExpressionNode<T> {
    private final Expression<T> condition;
    private final Expression<T> whenTrue;
    private final Expression<T> whenFalse;
    private final Predicate<T> truthiness;

    public ConditionalExpression(Expression<T> condition, Expression<T> whenTrue, Expression<T> whenFalse,
                                 Predicate<T> truthiness) {
        this.condition = condition;
        this.whenTrue = whenTrue;
        this.whenFalse = whenFalse;
        this.truthiness = truthiness;
    }

    @Override
    public T evaluate(ExecutionContext<T> context) throws UndefinedVariableException {
        return truthiness.test(condition.evaluate(context))
                ? whenTrue.evaluate(context)
                : whenFalse.evaluate(context);
    }

    @Override
    public String toText() {
        return "(IF " + condition.toText() + " THEN " + whenTrue.toText() + " ELSE " + whenFalse.toText() + ")";
    }

    @Override
    public List<Expression<T>> children() {
        return Arrays.asList(condition, whenTrue, whenFalse);
    }
}
