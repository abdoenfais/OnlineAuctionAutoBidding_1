package com.project.model;

import java.util.Locale;
import java.util.Set;

/** Reserved words of the language (case-insensitive in the source, stored upper-case). */
public final class Keywords {
    public static final String LET = "LET";
    public static final String PRINT = "PRINT";
    public static final String IF = "IF";
    public static final String THEN = "THEN";
    public static final String ELSE = "ELSE";

    private static final Set<String> RESERVED = Set.of(LET, PRINT, IF, THEN, ELSE);

    private Keywords() {
    }

    public static boolean isKeyword(String word) {
        return RESERVED.contains(word.toUpperCase(Locale.ROOT));
    }
}
