package com.auction.io;

import com.auction.exception.DataFormatException;
import java.util.ArrayList;
import java.util.List;

/** Splits one CSV line; supports quoted fields and doubled quotes, not multi-line fields. */
final class CsvParser {
    private CsvParser() { }

    static List<String> split(String line) throws DataFormatException {
        List<String> result = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean insideQuotes = false;
        boolean closedQuote = false;
        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (insideQuotes) {
                if (current != '"') {
                    field.append(current);
                } else if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    insideQuotes = false;
                    closedQuote = true;
                }
            } else if (current == ',') {
                result.add(field.toString().trim());
                field.setLength(0);
                closedQuote = false;
            } else if (current == '"' && !closedQuote && field.toString().isBlank()) {
                field.setLength(0);
                insideQuotes = true;
            } else if (current == '"' || (closedQuote && !Character.isWhitespace(current))) {
                throw new DataFormatException("علامة اقتباس CSV في موضع غير صحيح.");
            } else {
                field.append(current);
            }
        }
        if (insideQuotes) {
            throw new DataFormatException("علامة اقتباس CSV غير مغلقة.");
        }
        result.add(field.toString().trim());
        return result;
    }
}
