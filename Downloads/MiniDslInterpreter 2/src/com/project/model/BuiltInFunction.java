package com.project.model;

import java.util.List;
import java.util.function.Function;

/**
 * A function of the language (MAX, SQRT, ROUND ...). New functions are added with a single lambda:
 * {@code BuiltInFunction.of("DOUBLE", 1, 1, args -> args.get(0) * 2)}.
 */
public interface BuiltInFunction<T extends Number> {

    String getName();

    int getMinArgs();

    /** Maximum number of arguments; a negative value means "unlimited". */
    int getMaxArgs();

    T apply(List<T> arguments);

    default boolean acceptsArgumentCount(int count) {
        return count >= getMinArgs() && (getMaxArgs() < 0 || count <= getMaxArgs());
    }

    /** Creates a function whose body is the given lambda. */
    static <T extends Number> BuiltInFunction<T> of(String name, int minArgs, int maxArgs, Function<List<T>, T> body) {
        return new LambdaFunction<>(name, minArgs, maxArgs, body);
    }
}
