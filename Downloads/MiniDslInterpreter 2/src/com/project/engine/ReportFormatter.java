package com.project.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns an ExecutionReport into the text of output.txt (writing it to disk is the io package's job). */
public class ReportFormatter<T extends Number> {
    private static final String HEAVY = "=".repeat(78);
    private static final String LIGHT = "-".repeat(78);

    private final LanguageDefinition<T> language;

    public ReportFormatter(LanguageDefinition<T> language) {
        this.language = language;
    }

    public List<String> build(String programName, ExecutionReport<T> report) {
        List<String> out = new ArrayList<>();
        out.add(HEAVY);
        out.add("MINI DSL INTERPRETER - EXECUTION REPORT");
        out.add(HEAVY);
        out.add(row("Program file", programName));
        out.add(row("Total lines", String.valueOf(report.getTotalLines())));
        out.add(row("Statements executed", String.valueOf(report.getExecutedStatements())));
        out.add(row("Expression nodes built", String.valueOf(report.getNodeCount())));
        out.add(row("Lines with errors", String.valueOf(report.getErrors().size())));
        report.largestVariable().ifPresent(e ->
                out.add(row("Largest variable", e.getKey() + " = " + language.format(e.getValue()))));
        out.add("");

        out.add("PROGRAM OUTPUT");
        out.add(LIGHT);
        if (report.getOutput().isEmpty()) {
            out.add("(no output)");
        }
        out.addAll(report.getOutput());
        out.add("");

        out.add("FINAL VARIABLES");
        out.add(LIGHT);
        if (report.getVariables().isEmpty()) {
            out.add("(none)");
        }
        report.getVariables().forEach((name, value) ->
                out.add(String.format(Locale.US, "%-18s = %s", name, language.format(value))));
        out.add("");

        out.add("ERRORS BY LINE");
        out.add(LIGHT);
        if (report.getErrors().isEmpty()) {
            out.add("(none)");
        }
        for (LineError e : report.getErrors()) {
            out.add(String.format(Locale.US, "line %-3d | %s", e.getLineNumber(), e.getSourceText()));
            out.add("         -> " + e.getError().getClass().getSimpleName() + ": " + e.getError().getMessage());
        }
        out.add("");

        out.add("ERRORS BY TYPE");
        out.add(LIGHT);
        if (report.getErrors().isEmpty()) {
            out.add("(none)");
        }
        report.errorsByType().forEach((type, count) -> out.add(row(type, String.valueOf(count))));
        out.add(HEAVY);
        return out;
    }

    private static String row(String label, String value) {
        return String.format(Locale.US, "%-28s: %s", label, value);
    }
}
