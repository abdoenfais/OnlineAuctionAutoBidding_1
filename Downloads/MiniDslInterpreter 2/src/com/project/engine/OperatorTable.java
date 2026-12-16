package com.project.engine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BinaryOperator;

/**
 * Registry of the infix operators: {@code Map<String, OperatorDefinition<T>>}. The lexer and the parser are
 * driven by this table, so a NEW OPERATOR needs only one line:
 * {@code table.register("@", 3, (a, b) -> (a + b) / 2)}.
 */
public class OperatorTable<T extends Number> {
    private static final String FORBIDDEN_CHARS = "(),\"#";

    private final Map<String, OperatorDefinition<T>> operators = new LinkedHashMap<>();

    public OperatorTable<T> register(String symbol, int precedence, boolean rightAssociative,
                                     BinaryOperator<T> operation) {
        validateSymbol(symbol);
        if (precedence < 1) {
            throw new IllegalArgumentException("Precedence must be >= 1: " + precedence);
        }
        operators.put(symbol, new OperatorDefinition<>(symbol, precedence, rightAssociative, operation));
        return this;
    }

    /** Left-associative shortcut. */
    public OperatorTable<T> register(String symbol, int precedence, BinaryOperator<T> operation) {
        return register(symbol, precedence, false, operation);
    }

    public Optional<OperatorDefinition<T>> find(String symbol) {
        return Optional.ofNullable(operators.get(symbol));
    }

    public Set<String> symbols() {
        return Collections.unmodifiableSet(operators.keySet());
    }

    private static void validateSymbol(String symbol) {
        if (symbol == null || symbol.isEmpty() || symbol.equals("=")) {
            throw new IllegalArgumentException("Invalid operator symbol: '" + symbol + "'");
        }
        for (char c : symbol.toCharArray()) {
            if (Character.isLetterOrDigit(c) || c == '_' || Character.isWhitespace(c)
                    || FORBIDDEN_CHARS.indexOf(c) >= 0) {
                throw new IllegalArgumentException("Operator symbol '" + symbol + "' contains a reserved character");
            }
        }
    }
}
