package com.project.io;

import com.project.model.SourceLine;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reads a program file line by line, keeping the original line numbers (blank lines included). */
public class SourceFileReader {

    public List<SourceLine> read(Path file) throws IOException {
        if (!Files.exists(file) || !Files.isRegularFile(file)) {
            throw new FileNotFoundException("Program file not found: " + file.toAbsolutePath());
        }
        if (!Files.isReadable(file)) {
            throw new IOException("Program file is not readable: " + file.toAbsolutePath());
        }
        List<SourceLine> lines = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String text;
            int number = 0;
            while ((text = reader.readLine()) != null) {
                number++;
                if (number == 1 && text.startsWith("\uFEFF")) {
                    text = text.substring(1); // strip the BOM written by some Windows editors
                }
                lines.add(new SourceLine(number, text));
            }
        }
        return lines;
    }
}
