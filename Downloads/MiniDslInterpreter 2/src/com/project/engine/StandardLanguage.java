package com.project.engine;

import com.project.exception.DivisionByZeroException;
import com.project.exception.MathDomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.function.BinaryOperator;

/**
 * The default language: values are doubles. Every operation and function is registered here as a lambda
 * (or method reference) - no switch statements anywhere. Comparisons return 1.0 (true) or 0.0 (false).
 */
public final class StandardLanguage {
    private static final double EPSILON = 1e-9;

    private StandardLanguage() {
    }

    public static LanguageDefinition<Double> create() {
        OperatorTable<Double> operators = new OperatorTable<>();
        operators.register("==", 1, (a, b) -> bool(Math.abs(a - b) < EPSILON))
                 .register("!=", 1, (a, b) -> bool(Math.abs(a - b) >= EPSILON))
                 .register("<", 1, (a, b) -> bool(a < b))
                 .register(">", 1, (a, b) -> bool(a > b))
                 .register("<=", 1, (a, b) -> bool(a <= b))
                 .register(">=", 1, (a, b) -> bool(a >= b))
                 .register("+", 2, finite("+", Double::sum))
                 .register("-", 2, finite("-", (a, b) -> a - b))
                 .register("*", 3, finite("*", (a, b) -> a * b))
                 .register("/", 3, (a, b) -> {
                     if (b == 0.0) {
                         throw new DivisionByZeroException("/");
                     }
                     return a / b;
                 })
                 .register("%", 3, (a, b) -> {
                     if (b == 0.0) {
                         throw new DivisionByZeroException("%");
                     }
                     return a % b;
                 })
                 .register("^", 4, true, StandardLanguage::power);

        FunctionRegistry<Double> functions = new FunctionRegistry<>();
        functions.register("MAX", 1, -1, args -> Collections.max(args))
                 .register("MIN", 1, -1, args -> Collections.min(args))
                 .register("SUM", 1, -1, args -> args.stream().mapToDouble(Double::doubleValue).sum())
                 .register("AVG", 1, -1, args -> args.stream().mapToDouble(Double::doubleValue).average().orElse(0.0))
                 .register("ABS", 1, 1, args -> Math.abs(args.get(0)))
                 .register("FLOOR", 1, 1, args -> Math.floor(args.get(0)))
                 .register("CEIL", 1, 1, args -> Math.ceil(args.get(0)))
                 .register("POW", 2, 2, args -> power(args.get(0), args.get(1)))
                 .register("SQRT", 1, 1, args -> {
                     double x = args.get(0);
                     if (x < 0) {
                         throw new MathDomainException("SQRT", "cannot take the square root of " + format(x));
                     }
                     return Math.sqrt(x);
                 })
                 .register("ROUND", 1, 2, args -> {
                     double x = args.get(0);
                     double decimals = args.size() > 1 ? args.get(1) : 0.0;
                     if (decimals < 0 || decimals > 10 || decimals != Math.rint(decimals)) {
                         throw new MathDomainException("ROUND", "decimals must be an integer between 0 and 10");
                     }
                     if (Double.isNaN(x) || Double.isInfinite(x)) {
                         return x;
                     }
                     return BigDecimal.valueOf(x).setScale((int) decimals, RoundingMode.HALF_UP).doubleValue();
                 });

        return new LanguageDefinition<>(operators, functions,
                Double::valueOf,          // number parser
                x -> -x,                  // negation
                x -> x != 0.0,            // truthiness
                StandardLanguage::format  // output formatter
        );
    }

    /** Math.pow that refuses results that are not usable numbers (NaN or Infinity) instead of passing them on silently. */
    private static double power(double base, double exponent) {
        double result = Math.pow(base, exponent);
        if (Double.isNaN(result)) {
            throw new MathDomainException("^", "the result of " + format(base) + " ^ " + format(exponent)
                    + " is not a real number");
        }
        if (Double.isInfinite(result)) {
            throw new MathDomainException("^", "the result of " + format(base) + " ^ " + format(exponent)
                    + " is undefined or too large");
        }
        return result;
    }

    /**
     * Higher-order function: wraps an operation so that an overflow (Infinity / NaN) becomes a clear
     * MathDomainException instead of a silent, meaningless value.
     */
    private static BinaryOperator<Double> finite(String symbol, BinaryOperator<Double> operation) {
        return (a, b) -> {
            double result = operation.apply(a, b);
            if (Double.isNaN(result) || Double.isInfinite(result)) {
                throw new MathDomainException(symbol, "the result overflows the range of numbers");
            }
            return result;
        };
    }

    private static double bool(boolean value) {
        return value ? 1.0 : 0.0;
    }

    /** Whole numbers print without decimals; others with at most 6 decimals and no trailing zeros. */
    static String format(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return String.valueOf(value);
        }
        return BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
