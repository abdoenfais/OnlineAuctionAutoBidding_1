package com.project.engine;

import com.project.exception.DslException;
import com.project.exception.DslRuntimeException;
import com.project.exception.SyntaxErrorException;
import com.project.model.ExecutionContext;
import com.project.model.SourceLine;
import com.project.model.Statement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Parses and executes programs line by line. It is FAULT TOLERANT: a line that fails (syntax error,
 * undefined variable, division by zero ...) is recorded with its line number and the run continues
 * with the next line. The interpreter keeps its ExecutionContext between runs, which is what the REPL needs.
 */
public class Interpreter<T extends Number> {
    private final LanguageDefinition<T> language;
    private final Parser<T> parser;
    private final ExecutionContext<T> context = new ExecutionContext<>();

    public Interpreter(LanguageDefinition<T> language) {
        this.language = language;
        this.parser = new Parser<>(language);
    }

    public ExecutionReport<T> run(List<SourceLine> program) {
        List<String> output = new ArrayList<>();
        List<LineError> errors = new ArrayList<>();
        int executed = 0;
        int nodes = 0;
        for (SourceLine line : program) {
            try {
                Optional<Statement<T>> parsed = parser.parse(line.getText(), line.getNumber());
                if (parsed.isPresent()) {
                    Statement<T> statement = parsed.get();
                    statement.execute(context, output::add);
                    executed++;
                    nodes += statement.nodeCount();
                }
            } catch (DslException | DslRuntimeException e) {
                errors.add(new LineError(line.getNumber(), abbreviate(line.getText()), e));
            } catch (StackOverflowError e) { // absurdly deep nesting or a gigantic expression
                errors.add(new LineError(line.getNumber(), abbreviate(line.getText()),
                        new DslRuntimeException("Expression is nested too deeply or is too long to process", e)));
            } catch (RuntimeException e) { // an internal bug must never crash the run
                errors.add(new LineError(line.getNumber(), abbreviate(line.getText()),
                        new DslRuntimeException("Unexpected internal error: " + e, e)));
            }
        }
        return new ExecutionReport<>(program.size(), executed, nodes, output, errors, context.snapshot());
    }

    private static String abbreviate(String text) {
        String trimmed = text.trim();
        return trimmed.length() <= 100 ? trimmed : trimmed.substring(0, 100) + "... (" + trimmed.length() + " chars)";
    }

    /** Runs a single line (used by the interactive REPL). */
    public ExecutionReport<T> runLine(String text, int lineNumber) {
        return run(Collections.singletonList(new SourceLine(lineNumber, text)));
    }

    /** Shows how a line is understood (the parsed tree in infix form) without executing it. */
    public String explain(String text) throws SyntaxErrorException {
        Optional<Statement<T>> parsed = parser.parse(text, 1);
        return parsed.map(s -> s.describe() + "   [" + s.nodeCount() + " node(s)]").orElse("(empty line)");
    }

    public Map<String, T> getVariables() {
        return context.snapshot();
    }

    public LanguageDefinition<T> getLanguage() {
        return language;
    }

    public void reset() {
        context.clear();
    }
}
