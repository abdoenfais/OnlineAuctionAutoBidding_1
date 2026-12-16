package com.project.app;

import com.project.engine.ExecutionReport;
import com.project.engine.Interpreter;
import com.project.engine.LanguageDefinition;
import com.project.engine.ReportFormatter;
import com.project.engine.StandardLanguage;
import com.project.exception.SyntaxErrorException;
import com.project.io.ErrorLogger;
import com.project.io.SourceFileReader;
import com.project.io.TextFileWriter;
import com.project.model.SourceLine;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

/**
 * Entry point: wires the layers together (io -> engine -> io) and holds NO language logic.
 * Usage: java com.project.app.Main [programFile] [--repl | --batch]
 */
public final class Main {
    private static final String DEFAULT_PROGRAM = "data/program.dsl";
    private static final String OUTPUT_FILE = "output.txt";
    private static final String ERROR_LOG_FILE = "log_error.txt";

    private Main() {
    }

    public static void main(String[] args) {
        Path programFile = Paths.get(DEFAULT_PROGRAM);
        boolean replNow = false;
        boolean batchOnly = false;
        for (String arg : args) {
            if ("--repl".equals(arg)) {
                replNow = true;
            } else if ("--batch".equals(arg)) {
                batchOnly = true;
            } else {
                programFile = Paths.get(arg);
            }
        }
        try {
            run(programFile, replNow, batchOnly);
        } catch (IOException e) {
            System.err.println("FATAL: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void run(Path programFile, boolean replNow, boolean batchOnly) throws IOException {
        // 1) read the program
        List<SourceLine> program = new SourceFileReader().read(programFile);

        // 2) interpret it (errors never stop the run)
        LanguageDefinition<Double> language = StandardLanguage.create();
        Interpreter<Double> interpreter = new Interpreter<>(language);
        ExecutionReport<Double> report = interpreter.run(program);

        // 3) error report with line numbers
        String programName = programFile.getFileName().toString();
        ErrorLogger errorLogger = new ErrorLogger();
        report.getErrors().forEach(e -> errorLogger.log(programName, e.getLineNumber(),
                e.getError() instanceof SyntaxErrorException ? "SYNTAX" : "EXECUTION",
                e.getError(), e.getSourceText()));

        // 4) write output.txt and log_error.txt next to the program file
        Path dir = programFile.toAbsolutePath().getParent();
        List<String> reportLines = new ReportFormatter<>(language).build(programName, report);
        TextFileWriter.write(dir.resolve(OUTPUT_FILE), reportLines);
        errorLogger.writeTo(dir.resolve(ERROR_LOG_FILE));

        reportLines.forEach(System.out::println);
        System.out.println("\nFiles written to " + dir + ": " + OUTPUT_FILE + ", " + ERROR_LOG_FILE);

        // 5) optional interactive console
        if (batchOnly) {
            return;
        }
        Scanner scanner = new Scanner(System.in);
        if (!replNow) {
            System.out.print("\nOpen the interactive console? (y/N): ");
            System.out.flush();
            if (!scanner.hasNextLine() || !scanner.nextLine().trim().equalsIgnoreCase("y")) {
                return;
            }
        }
        new ReplConsole(interpreter, scanner, System.out).run();
    }
}
