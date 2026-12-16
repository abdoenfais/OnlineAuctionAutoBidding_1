package com.project.engine;

import com.project.exception.SyntaxErrorException;
import com.project.model.Keywords;
import com.project.model.Token;
import com.project.model.TokenType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Turns one line of source text into tokens. Operator symbols are NOT hard-coded: they come from the
 * OperatorTable (longest match first), so operators registered later are recognised automatically.
 * A '#' outside a string starts a comment that runs to the end of the line.
 */
public class Lexer {
    private final List<String> operatorSymbols = new ArrayList<>();

    public Lexer(Collection<String> symbols) {
        operatorSymbols.addAll(symbols);
        operatorSymbols.add("="); // assignment of LET
        operatorSymbols.sort(Comparator.comparingInt(String::length).reversed());
    }

    public List<Token> tokenize(String text, int lineNumber) throws SyntaxErrorException {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            int column = i + 1;
            if (Character.isWhitespace(c)) {
                i++;
            } else if (c == '#') {
                break; // comment
            } else if (Character.isDigit(c) || (c == '.' && i + 1 < text.length() && Character.isDigit(text.charAt(i + 1)))) {
                i = readNumber(text, i, lineNumber, tokens);
            } else if (Character.isLetter(c) || c == '_') {
                int end = i;
                while (end < text.length() && (Character.isLetterOrDigit(text.charAt(end)) || text.charAt(end) == '_')) {
                    end++;
                }
                String word = text.substring(i, end);
                tokens.add(Keywords.isKeyword(word)
                        ? new Token(TokenType.KEYWORD, word.toUpperCase(Locale.ROOT), lineNumber, column)
                        : new Token(TokenType.IDENTIFIER, word, lineNumber, column));
                i = end;
            } else if (c == '"') {
                int end = text.indexOf('"', i + 1);
                if (end < 0) {
                    throw new SyntaxErrorException(lineNumber, column, "Unterminated string literal");
                }
                tokens.add(new Token(TokenType.STRING, text.substring(i + 1, end), lineNumber, column));
                i = end + 1;
            } else if (c == '(') {
                tokens.add(new Token(TokenType.LPAREN, "(", lineNumber, column));
                i++;
            } else if (c == ')') {
                tokens.add(new Token(TokenType.RPAREN, ")", lineNumber, column));
                i++;
            } else if (c == ',') {
                tokens.add(new Token(TokenType.COMMA, ",", lineNumber, column));
                i++;
            } else {
                final int position = i;
                String symbol = operatorSymbols.stream()
                        .filter(s -> text.startsWith(s, position))
                        .findFirst()
                        .orElseThrow(() -> new SyntaxErrorException(lineNumber, column, "Unexpected character '" + c + "'"));
                tokens.add(new Token(TokenType.OPERATOR, symbol, lineNumber, column));
                i += symbol.length();
            }
        }
        tokens.add(new Token(TokenType.END, "", lineNumber, text.length() + 1));
        return tokens;
    }

    /** Reads a decimal number starting at {@code start}; returns the index after it. */
    private int readNumber(String text, int start, int lineNumber, List<Token> tokens) throws SyntaxErrorException {
        int end = start;
        while (end < text.length() && (Character.isDigit(text.charAt(end)) || text.charAt(end) == '.')) {
            end++;
        }
        int wordEnd = end;
        while (wordEnd < text.length() && (Character.isLetterOrDigit(text.charAt(wordEnd)) || text.charAt(wordEnd) == '_')) {
            wordEnd++;
        }
        String lexeme = text.substring(start, wordEnd);
        if (wordEnd > end) { // digits glued to letters, e.g. 12abc
            throw new SyntaxErrorException(lineNumber, start + 1, "Malformed number '" + lexeme + "'");
        }
        try {
            Double.parseDouble(lexeme); // validates things like 1.2.3 (the NumberFormatException is kept as cause)
        } catch (NumberFormatException e) {
            throw new SyntaxErrorException(lineNumber, start + 1, "Malformed number '" + lexeme + "'", e);
        }
        tokens.add(new Token(TokenType.NUMBER, lexeme, lineNumber, start + 1));
        return end;
    }
}
