package com.auction.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/** Single place for the money rules: two decimals and at most twelve integer digits. */
public final class Money {
    private static final int MAX_INTEGER_DIGITS = 12;
    private static final Pattern PLAIN_NUMBER =
            Pattern.compile("-?\\p{Nd}{1,12}(\\.\\p{Nd}{1,2})?");

    private Money() { }

    /** Parses plain decimal text. Scientific notation is rejected so huge exponents never reach the engine. */
    public static BigDecimal parse(String text) {
        String value = text == null ? "" : text.trim();
        if (!PLAIN_NUMBER.matcher(value).matches()) {
            throw new NumberFormatException("صيغة مبلغ غير صالحة: " + value);
        }
        return new BigDecimal(value);
    }

    /** Validates a positive amount and returns it with exactly two decimals. */
    public static BigDecimal requirePositive(BigDecimal value, String field) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException(field + " يجب أن يكون أكبر من صفر.");
        }
        return requireInRange(value, field);
    }

    /** Same as {@link #requirePositive} but zero is allowed (wallet balances). */
    public static BigDecimal requireNonNegative(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(field + " لا يمكن أن يكون سالباً.");
        }
        return requireInRange(value, field);
    }

    private static BigDecimal requireInRange(BigDecimal value, String field) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (value.signum() != 0 && (stripped.scale() > 2
                || (long) stripped.precision() - stripped.scale() > MAX_INTEGER_DIGITS)) {
            throw new IllegalArgumentException(field + " خارج النطاق المسموح (منزلتان عشريتان و"
                    + MAX_INTEGER_DIGITS + " خانة صحيحة كحد أقصى).");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
