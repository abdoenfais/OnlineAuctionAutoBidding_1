package com.project.model;

/** One physical line of the program file together with its 1-based line number. Immutable. */
public final class SourceLine {
    private final int number;
    private final String text;

    public SourceLine(int number, String text) {
        this.number = number;
        this.text = text;
    }

    public int getNumber() {
        return number;
    }

    public String getText() {
        return text;
    }
}
