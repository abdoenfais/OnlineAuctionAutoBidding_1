package com.project.engine;

/** An error met while running one line of a program: the line, its text and what went wrong. */
public final class LineError {
    private final int lineNumber;
    private final String sourceText;
    private final Exception error;

    public LineError(int lineNumber, String sourceText, Exception error) {
        this.lineNumber = lineNumber;
        this.sourceText = sourceText;
        this.error = error;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getSourceText() {
        return sourceText;
    }

    public Exception getError() {
        return error;
    }
}
