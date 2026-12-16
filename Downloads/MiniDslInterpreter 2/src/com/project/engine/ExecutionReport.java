package com.project.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Immutable summary of one program run. */
public final class ExecutionReport<T extends Number> {
    private final int totalLines;
    private final int executedStatements;
    private final int nodeCount;
    private final List<String> output;
    private final List<LineError> errors;
    private final Map<String, T> variables;

    ExecutionReport(int totalLines, int executedStatements, int nodeCount, List<String> output,
                    List<LineError> errors, Map<String, T> variables) {
        this.totalLines = totalLines;
        this.executedStatements = executedStatements;
        this.nodeCount = nodeCount;
        this.output = Collections.unmodifiableList(new ArrayList<>(output));
        this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
        this.variables = Collections.unmodifiableMap(new LinkedHashMap<>(variables));
    }

    public int getTotalLines() {
        return totalLines;
    }

    public int getExecutedStatements() {
        return executedStatements;
    }

    /** Total expression-tree nodes built by the executed statements. */
    public int getNodeCount() {
        return nodeCount;
    }

    public List<String> getOutput() {
        return output;
    }

    public List<LineError> getErrors() {
        return errors;
    }

    public Map<String, T> getVariables() {
        return variables;
    }

    /** The variable holding the biggest value - possible because T is bounded by Number (doubleValue()). */
    public Optional<Map.Entry<String, T>> largestVariable() {
        return variables.entrySet().stream()
                .max(Comparator.comparingDouble((Map.Entry<String, T> e) -> e.getValue().doubleValue()));
    }

    /** Number of errors per exception type, alphabetically ordered. */
    public Map<String, Long> errorsByType() {
        return errors.stream().collect(Collectors.groupingBy(
                e -> e.getError().getClass().getSimpleName(), TreeMap::new, Collectors.counting()));
    }
}
