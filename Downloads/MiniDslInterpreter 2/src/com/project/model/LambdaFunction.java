package com.project.model;

import java.util.List;
import java.util.function.Function;

/** Package-private implementation of BuiltInFunction that delegates to a lambda. */
final class LambdaFunction<T extends Number> implements BuiltInFunction<T> {
    private final String name;
    private final int minArgs;
    private final int maxArgs;
    private final Function<List<T>, T> body;

    LambdaFunction(String name, int minArgs, int maxArgs, Function<List<T>, T> body) {
        this.name = name.toUpperCase(java.util.Locale.ROOT);
        this.minArgs = minArgs;
        this.maxArgs = maxArgs;
        this.body = body;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public int getMinArgs() {
        return minArgs;
    }

    @Override
    public int getMaxArgs() {
        return maxArgs;
    }

    @Override
    public T apply(List<T> arguments) {
        return body.apply(arguments);
    }
}
