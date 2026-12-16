package com.project.app;

import com.project.engine.ExecutionReport;
import com.project.engine.Interpreter;
import com.project.exception.SyntaxErrorException;

import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.function.Consumer;

/**
 * Interactive console (REPL): type statements and see the result immediately. Lines starting with ':' are
 * commands, stored in a Map of lambdas - no switch statement.
 */
public class ReplConsole {
    private final Interpreter<Double> interpreter;
    private final Scanner scanner;
    private final PrintStream out;
    private final Map<String, Consumer<String>> commands = new LinkedHashMap<>();
    private boolean running = true;
    private int lineCounter = 0;

    public ReplConsole(Interpreter<Double> interpreter, Scanner scanner, PrintStream out) {
        this.interpreter = interpreter;
        this.scanner = scanner;
        this.out = out;
        commands.put(":help", arg -> printHelp());
        commands.put(":vars", arg -> printVariables());
        commands.put(":funcs", arg -> out.println("Functions: "
                + String.join(", ", interpreter.getLanguage().getFunctions().names())));
        commands.put(":ops", arg -> out.println("Operators: "
                + String.join("  ", interpreter.getLanguage().getOperators().symbols())));
        commands.put(":explain", this::explain);
        commands.put(":reset", arg -> {
            interpreter.reset();
            out.println("All variables cleared.");
        });
        commands.put(":quit", arg -> running = false);
    }

    public void run() {
        out.println("Mini DSL interactive console. Type :help for the commands, :quit to leave.");
        while (running) {
            out.print("dsl> ");
            out.flush();
            if (!scanner.hasNextLine()) {
                break;
            }
            handle(scanner.nextLine().trim());
        }
        out.println("Bye.");
    }

    private void handle(String input) {
        if (input.isEmpty()) {
            return;
        }
        if (input.startsWith(":")) {
            int space = input.indexOf(' ');
            String name = (space < 0 ? input : input.substring(0, space)).toLowerCase(Locale.ROOT);
            String argument = space < 0 ? "" : input.substring(space + 1).trim();
            Consumer<String> command = commands.get(name);
            if (command == null) {
                out.println("Unknown command " + name + " (try :help)");
            } else {
                command.accept(argument);
            }
            return;
        }
        ExecutionReport<Double> report = interpreter.runLine(input, ++lineCounter);
        report.getOutput().forEach(out::println);
        report.getErrors().forEach(e -> out.println("  error: " + e.getError().getMessage()));
    }

    private void explain(String text) {
        try {
            out.println(interpreter.explain(text));
        } catch (SyntaxErrorException e) {
            out.println("  error: " + e.getMessage());
        }
    }

    private void printVariables() {
        Map<String, Double> variables = interpreter.getVariables();
        if (variables.isEmpty()) {
            out.println("(no variables yet)");
        }
        variables.forEach((name, value) ->
                out.println(String.format(Locale.US, "%-16s = %s", name, interpreter.getLanguage().format(value))));
    }

    private void printHelp() {
        out.println("Statements : LET x = expression   |   PRINT \"text\", expression, ...");
        out.println("Expressions: numbers, variables, + - * / % ^, comparisons, MAX(..), IF c THEN a ELSE b ...");
        out.println("Commands   : :vars  :funcs  :ops  :explain <statement>  :reset  :quit");
    }
}
