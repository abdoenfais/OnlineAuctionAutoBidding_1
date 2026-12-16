package com.project.io;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Collects every error met while a program runs and saves them to log_error.txt. Each entry keeps the
 * line number, the exception class, the message, the offending source text and - for chained
 * exceptions - the ROOT cause.
 */
public class ErrorLogger {
    private final List<String> entries = new ArrayList<>();
    private final Map<String, Integer> countByCategory = new TreeMap<>();

    public void log(String source, int lineNumber, String category, Throwable error, String sourceText) {
        StringBuilder text = new StringBuilder();
        text.append('[').append(category).append("] ").append(source);
        if (lineNumber > 0) {
            text.append(" line ").append(lineNumber);
        }
        text.append(" -> ").append(error.getClass().getSimpleName()).append(": ").append(error.getMessage());
        Throwable root = error;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        if (root != error) {
            text.append(" | root cause: ").append(root.getClass().getSimpleName())
                .append(": ").append(root.getMessage());
        }
        if (sourceText != null && !sourceText.isEmpty()) {
            text.append(" | code: ").append(sourceText);
        }
        entries.add(text.toString());
        countByCategory.merge(category, 1, Integer::sum);
    }

    public int count(String category) {
        return countByCategory.getOrDefault(category, 0);
    }

    public int total() {
        return entries.size();
    }

    public void writeTo(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("# Error log - every line that could not be executed");
        lines.add("# Total entries: " + entries.size() + " " + countByCategory);
        if (entries.isEmpty()) {
            lines.add("(no errors)");
        }
        lines.addAll(entries);
        TextFileWriter.write(file, lines);
    }
}
