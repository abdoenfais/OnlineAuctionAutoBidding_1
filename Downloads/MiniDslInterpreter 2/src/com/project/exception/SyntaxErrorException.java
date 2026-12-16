package com.project.exception;

/** Checked: the source text breaks the grammar. Always carries the line (and column when known). */
public class SyntaxErrorException extends DslException {
    private static final long serialVersionUID = 1L;
    private final int lineNumber;
    private final int column;

    public SyntaxErrorException(int lineNumber, int column, String detail) {
        super(format(lineNumber, column, detail));
        this.lineNumber = lineNumber;
        this.column = column;
    }

    /** Variant that keeps the low-level error (e.g. NumberFormatException) as the root cause. */
    public SyntaxErrorException(int lineNumber, int column, String detail, Throwable cause) {
        super(format(lineNumber, column, detail), cause);
        this.lineNumber = lineNumber;
        this.column = column;
    }

    private static String format(int lineNumber, int column, String detail) {
        return column > 0
                ? String.format("Syntax error at line %d, column %d: %s", lineNumber, column, detail)
                : String.format("Syntax error at line %d: %s", lineNumber, detail);
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public int getColumn() {
        return column;
    }
}
