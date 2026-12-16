package com.project.model;

import com.project.exception.UndefinedVariableException;

import java.util.function.Consumer;

/** One executable line of a program (LET ..., PRINT ...). */
public interface Statement<T extends Number> {

    /** Runs the statement; printed text is delivered to the output consumer. */
    void execute(ExecutionContext<T> context, Consumer<String> output) throws UndefinedVariableException;

    String describe();

    /** Number of expression-tree nodes behind this statement (a complexity metric for the report). */
    int nodeCount();
}
