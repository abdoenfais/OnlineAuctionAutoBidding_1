package com.project.engine;

import com.project.model.BuiltInFunction;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/** Registry of the built-in functions: {@code Map<String, BuiltInFunction<T>>} (names are case-insensitive). */
public class FunctionRegistry<T extends Number> {
    private final Map<String, BuiltInFunction<T>> functions = new LinkedHashMap<>();

    public FunctionRegistry<T> register(BuiltInFunction<T> function) {
        functions.put(function.getName(), function);
        return this;
    }

    /** One-line registration: {@code registry.register("DOUBLE", 1, 1, args -> args.get(0) * 2)}. */
    public FunctionRegistry<T> register(String name, int minArgs, int maxArgs, Function<List<T>, T> body) {
        return register(BuiltInFunction.of(name, minArgs, maxArgs, body));
    }

    public Optional<BuiltInFunction<T>> find(String name) {
        return Optional.ofNullable(functions.get(name.toUpperCase(Locale.ROOT)));
    }

    public Set<String> names() {
        return Collections.unmodifiableSet(functions.keySet());
    }
}
