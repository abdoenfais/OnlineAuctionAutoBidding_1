package com.project.engine;

import com.project.exception.SyntaxErrorException;
import com.project.model.BinaryOperationExpression;
import com.project.model.BuiltInFunction;
import com.project.model.ConditionalExpression;
import com.project.model.Expression;
import com.project.model.FunctionCallExpression;
import com.project.model.Keywords;
import com.project.model.LetStatement;
import com.project.model.NumberExpression;
import com.project.model.PrintPart;
import com.project.model.PrintStatement;
import com.project.model.Statement;
import com.project.model.Token;
import com.project.model.TokenType;
import com.project.model.UnaryOperationExpression;
import com.project.model.VariableExpression;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Recursive-descent parser with precedence climbing. Grammar (one statement per line):
 * <pre>
 *   statement   := LET identifier '=' expression | PRINT item (',' item)*
 *   item        := string | expression
 *   expression  := unary (operator unary)*           -- precedence / associativity come from the OperatorTable
 *   unary       := '-' unary | primary
 *   primary     := number | identifier | identifier '(' args ')' | '(' expression ')'
 *                | IF expression THEN expression ELSE expression
 * </pre>
 * The tokens of a line are consumed through a {@code Deque<Token>}. All the knowledge about operators,
 * functions and the value type T comes from the LanguageDefinition.
 */
public class Parser<T extends Number> {
    private final LanguageDefinition<T> language;

    public Parser(LanguageDefinition<T> language) {
        this.language = language;
    }

    /** Parses one source line; returns empty for blank / comment-only lines. */
    public Optional<Statement<T>> parse(String text, int lineNumber) throws SyntaxErrorException {
        // a fresh lexer per line, so operators registered after construction are recognised
        List<Token> tokens = new Lexer(language.getOperators().symbols()).tokenize(text, lineNumber);
        if (tokens.size() == 1) { // only the END token
            return Optional.empty();
        }
        return Optional.of(new LineParser(tokens).parseStatement());
    }

    /** Parsing state of ONE line (kept apart so the Parser itself stays stateless and reusable). */
    private final class LineParser {
        private final Deque<Token> tokens;
        private final int line;

        private LineParser(List<Token> tokenList) {
            this.tokens = new ArrayDeque<>(tokenList);
            this.line = tokenList.get(0).getLine();
        }

        private Token peek() {
            return tokens.peekFirst();
        }

        /** Consumes and returns the next token; the END token is never consumed. */
        private Token advance() {
            Token token = tokens.peekFirst();
            if (token.getType() != TokenType.END) {
                tokens.pollFirst();
            }
            return token;
        }

        private SyntaxErrorException error(Token at, String message) {
            return new SyntaxErrorException(line, at.getColumn(), message);
        }

        private Token expect(TokenType type, String description) throws SyntaxErrorException {
            Token token = peek();
            if (token.getType() != type) {
                throw error(token, "Expected " + description + " but found " + token);
            }
            return advance();
        }

        private void expectKeyword(String word) throws SyntaxErrorException {
            Token token = peek();
            if (!token.isKeyword(word)) {
                throw error(token, "Expected " + word + " but found " + token);
            }
            advance();
        }

        private void expectEnd() throws SyntaxErrorException {
            Token token = peek();
            if (token.getType() != TokenType.END) {
                throw error(token, "Unexpected " + token + " after the end of the statement");
            }
        }

        private Statement<T> parseStatement() throws SyntaxErrorException {
            Token first = peek();
            if (first.isKeyword(Keywords.LET)) {
                return parseLet();
            }
            if (first.isKeyword(Keywords.PRINT)) {
                return parsePrint();
            }
            throw error(first, "A statement must start with LET or PRINT but found " + first);
        }

        private Statement<T> parseLet() throws SyntaxErrorException {
            advance(); // LET
            Token name = expect(TokenType.IDENTIFIER, "a variable name after LET");
            Token assign = peek();
            if (!assign.isOperator("=")) {
                throw error(assign, "Expected '=' after the variable name but found " + assign);
            }
            advance();
            Expression<T> value = parseExpression(0);
            expectEnd();
            return new LetStatement<>(name.getText(), value);
        }

        private Statement<T> parsePrint() throws SyntaxErrorException {
            advance(); // PRINT
            if (peek().getType() == TokenType.END) {
                throw error(peek(), "PRINT needs at least one item");
            }
            List<PrintPart<T>> parts = new ArrayList<>();
            int nodes = 0;
            while (true) {
                if (peek().getType() == TokenType.STRING) {
                    String text = advance().getText();
                    parts.add(context -> text);
                    nodes++;
                } else {
                    Expression<T> expression = parseExpression(0);
                    parts.add(context -> language.format(expression.evaluate(context)));
                    nodes += expression.size();
                }
                if (peek().getType() == TokenType.COMMA) {
                    advance();
                } else {
                    break;
                }
            }
            expectEnd();
            return new PrintStatement<>(parts, nodes);
        }

        /** Precedence climbing: only operators binding at least as tight as minPrecedence are consumed. */
        private Expression<T> parseExpression(int minPrecedence) throws SyntaxErrorException {
            Expression<T> left = parseUnary();
            while (peek().getType() == TokenType.OPERATOR) {
                Optional<OperatorDefinition<T>> found = language.getOperators().find(peek().getText());
                if (!found.isPresent() || found.get().getPrecedence() < minPrecedence) {
                    break; // not an infix operator (e.g. '=') or binds too loosely for this level
                }
                OperatorDefinition<T> operator = found.get();
                advance();
                int nextMinimum = operator.isRightAssociative() ? operator.getPrecedence() : operator.getPrecedence() + 1;
                Expression<T> right = parseExpression(nextMinimum);
                left = new BinaryOperationExpression<>(operator.getSymbol(), left, right, operator.getOperation());
            }
            return left;
        }

        /** Unary minus binds looser than '^' but tighter than '*': -2^2 is -4 and -a*b is (-a)*b. */
        private Expression<T> parseUnary() throws SyntaxErrorException {
            if (peek().isOperator("+")) { // unary plus changes nothing: +5 is 5
                advance();
                return parseUnary();
            }
            if (peek().isOperator("-")) {
                advance();
                int power = language.getOperators().find("^")
                        .map(OperatorDefinition::getPrecedence).orElse(Integer.MAX_VALUE);
                Expression<T> operand = parseExpression(power);
                return new UnaryOperationExpression<>("-", operand, language.getNegation());
            }
            return parsePrimary();
        }

        private Expression<T> parsePrimary() throws SyntaxErrorException {
            Token token = advance();
            if (token.getType() == TokenType.NUMBER) {
                try {
                    return new NumberExpression<>(language.parseNumber(token.getText()));
                } catch (NumberFormatException e) {
                    throw new SyntaxErrorException(line, token.getColumn(), "Malformed number " + token, e);
                }
            }
            if (token.getType() == TokenType.IDENTIFIER) {
                return peek().getType() == TokenType.LPAREN ? parseFunctionCall(token) : new VariableExpression<>(token.getText());
            }
            if (token.getType() == TokenType.LPAREN) {
                Expression<T> inner = parseExpression(0);
                expect(TokenType.RPAREN, "')'");
                return inner;
            }
            if (token.isKeyword(Keywords.IF)) {
                return parseConditional();
            }
            throw error(token, token.getType() == TokenType.END
                    ? "Unexpected end of line, an expression is missing"
                    : "Unexpected " + token + ", expected a number, variable, function call, '(' or IF");
        }

        private Expression<T> parseFunctionCall(Token nameToken) throws SyntaxErrorException {
            BuiltInFunction<T> function = language.getFunctions().find(nameToken.getText())
                    .orElseThrow(() -> error(nameToken, "Unknown function '" + nameToken.getText() + "'"));
            advance(); // '('
            List<Expression<T>> arguments = new ArrayList<>();
            if (peek().getType() != TokenType.RPAREN) {
                arguments.add(parseExpression(0));
                while (peek().getType() == TokenType.COMMA) {
                    advance();
                    arguments.add(parseExpression(0));
                }
            }
            expect(TokenType.RPAREN, "')' to close the call of " + function.getName());
            if (!function.acceptsArgumentCount(arguments.size())) {
                throw error(nameToken, "Function " + function.getName() + " expects " + describeArity(function)
                        + " argument(s) but got " + arguments.size());
            }
            return new FunctionCallExpression<>(function, arguments);
        }

        private String describeArity(BuiltInFunction<T> function) {
            if (function.getMaxArgs() < 0) {
                return "at least " + function.getMinArgs();
            }
            return function.getMinArgs() == function.getMaxArgs()
                    ? String.valueOf(function.getMinArgs())
                    : function.getMinArgs() + " to " + function.getMaxArgs();
        }

        private Expression<T> parseConditional() throws SyntaxErrorException {
            Expression<T> condition = parseExpression(0);
            expectKeyword(Keywords.THEN);
            Expression<T> whenTrue = parseExpression(0);
            expectKeyword(Keywords.ELSE);
            Expression<T> whenFalse = parseExpression(0);
            return new ConditionalExpression<>(condition, whenTrue, whenFalse, language.getTruthiness());
        }
    }
}
