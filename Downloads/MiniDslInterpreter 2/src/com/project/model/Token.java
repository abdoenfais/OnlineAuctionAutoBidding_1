package com.project.model;

/** A lexical unit of one source line. Immutable. */
public final class Token {
    private final TokenType type;
    private final String text;
    private final int line;
    private final int column;

    public Token(TokenType type, String text, int line, int column) {
        this.type = type;
        this.text = text;
        this.line = line;
        this.column = column;
    }

    public TokenType getType() {
        return type;
    }

    public String getText() {
        return text;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }

    public boolean isType(TokenType expected) {
        return type == expected;
    }

    public boolean isOperator(String symbol) {
        return type == TokenType.OPERATOR && text.equals(symbol);
    }

    public boolean isKeyword(String word) {
        return type == TokenType.KEYWORD && text.equals(word);
    }

    @Override
    public String toString() {
        return type == TokenType.END ? "end of line" : "'" + text + "'";
    }
}
