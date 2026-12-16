package com.project.engine;

import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Everything that makes the language work for a value type T, bundled in one object: operators, functions
 * and four small lambdas (parse a number, negate, decide truth, format for output). The Parser and the
 * Interpreter know nothing else about T, which keeps them completely generic.
 */
public class LanguageDefinition<T extends Number> {
    private final OperatorTable<T> operators;
    private final FunctionRegistry<T> functions;
    private final Function<String, T> numberParser;
    private final UnaryOperator<T> negation;
    private final Predicate<T> truthiness;
    private final Function<T, String> formatter;

    public LanguageDefinition(OperatorTable<T> operators, FunctionRegistry<T> functions,
                              Function<String, T> numberParser, UnaryOperator<T> negation,
                              Predicate<T> truthiness, Function<T, String> formatter) {
        this.operators = operators;
        this.functions = functions;
        this.numberParser = numberParser;
        this.negation = negation;
        this.truthiness = truthiness;
        this.formatter = formatter;
    }

    public OperatorTable<T> getOperators() {
        return operators;
    }

    public FunctionRegistry<T> getFunctions() {
        return functions;
    }

    public T parseNumber(String text) {
        return numberParser.apply(text);
    }

    public UnaryOperator<T> getNegation() {
        return negation;
    }

    public Predicate<T> getTruthiness() {
        return truthiness;
    }

    public String format(T value) {
        return formatter.apply(value);
    }
}
