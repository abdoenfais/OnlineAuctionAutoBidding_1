package com.project.model;

import com.project.exception.UndefinedVariableException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** PRINT "text", expr, ... - renders every part, joins them with a space and sends the line to the output. */
public class PrintStatement<T extends Number> implements Statement<T> {
    private final List<PrintPart<T>> parts;
    private final int nodes;

    public PrintStatement(List<PrintPart<T>> parts, int nodes) {
        this.parts = Collections.unmodifiableList(new ArrayList<>(parts));
        this.nodes = nodes;
    }

    @Override
    public void execute(ExecutionContext<T> context, Consumer<String> output) throws UndefinedVariableException {
        StringBuilder line = new StringBuilder();
        for (PrintPart<T> part : parts) {
            if (line.length() > 0) {
                line.append(' ');
            }
            line.append(part.render(context));
        }
        output.accept(line.toString()); // nothing is printed when a part fails
    }

    @Override
    public String describe() {
        return "PRINT (" + parts.size() + " item(s))";
    }

    @Override
    public int nodeCount() {
        return nodes;
    }
}
