package com.project.model;

import com.project.exception.UndefinedVariableException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generic execution context: the symbol table of a running program (variable name -> value of type T).
 * The interpreter uses ExecutionContext&lt;Double&gt;, but the class works for any value type.
 */
public class ExecutionContext<T extends Number> {
    private final Map<String, T> variables = new LinkedHashMap<>();

    public void set(String name, T value) {
        variables.put(name, value);
    }

    public T get(String name) throws UndefinedVariableException {
        if (!variables.containsKey(name)) {
            throw new UndefinedVariableException(name);
        }
        return variables.get(name);
    }

    public boolean isDefined(String name) {
        return variables.containsKey(name);
    }

    /** Read-only copy of the current variables (insertion ordered). */
    public Map<String, T> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(variables));
    }

    public void clear() {
        variables.clear();
    }
}
