package com.project.model;

import java.util.Collections;
import java.util.List;

/** Abstract base of the expression tree: leaves inherit the empty children list and a uniform toString(). */
public abstract class ExpressionNode<T extends Number> implements Expression<T> {

    @Override
    public List<Expression<T>> children() {
        return Collections.emptyList();
    }

    @Override
    public final String toString() {
        return toText();
    }
}
