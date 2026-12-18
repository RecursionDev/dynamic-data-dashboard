
package com.recursiondev.dashboard.util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class CsvTableParser {

    private CsvTableParser() {}

    public static final int MAX_ROWS = 50000;
    public static final int MAX_COLUMNS = 200;

    public record Table(
            List<String> headers,
            List<List<String>> rows
    ) {}

    public static Table parse(String input) {

        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException(
                    "CSV is empty"
            );
        }

        if (input.charAt(0) == '\uFEFF') {
            input = input.substring(1);
        }

        if (input.indexOf('\0') >= 0) {
            throw new IllegalArgumentException(
                    "CSV contains invalid characters"
            );
        }

        List<List<String>> records = new ArrayList<>();
        List<String> row = new ArrayList<>();

        StringBuilder field = new StringBuilder();

        boolean quoted = false;
        boolean closedQuote = false;
        boolean recordStarted = false;

        for (int i = 0; i < input.length(); i++) {

            char c = input.charAt(i);

            if (quoted) {

                if (c == '"') {

                    if (i + 1 < input.length()
                            && input.charAt(i + 1) == '"') {

                        field.append('"');
                        i++;

                    } else {
                        quoted = false;
                        closedQuote = true;
                    }

                } else {
                    field.append(c);
                }

                continue;
            }

            if (c == ',' || c == '\r' || c == '\n') {

                row.add(field.toString());
                field.setLength(0);
                closedQuote = false;

                if (row.size() > MAX_COLUMNS) {
                    throw new IllegalArgumentException(
                            "CSV has too many columns"
                    );
                }

                if (c == ',') {
                    recordStarted = true;
                    continue;
                }

                if (c == '\r'
                        && i + 1 < input.length()
                        && input.charAt(i + 1) == '\n') {
                    i++;
                }

                if (recordStarted
                        || row.size() > 1
                        || !row.get(0).isBlank()) {
                    append(records, row);
                }

                row = new ArrayList<>();
                recordStarted = false;

            } else if (
                    c == '"'
                            && field.length() == 0
                            && !closedQuote
            ) {

                quoted = true;
                recordStarted = true;

            } else {

                if (closedQuote || c == '"') {
                    throw new IllegalArgumentException(
                            "Invalid quote near CSV row "
                                    + (records.size() + 1)
                    );
                }

                field.append(c);
                recordStarted = true;
            }
        }

        if (quoted) {
            throw new IllegalArgumentException(
                    "CSV contains an unclosed quote"
            );
        }

        if (recordStarted
                || !row.isEmpty()
                || field.length() > 0) {

            row.add(field.toString());
            append(records, row);
        }

        if (records.size() < 2) {
            throw new IllegalArgumentException(
                    "CSV must have headers and data rows"
            );
        }

        List<String> headers = records.get(0)
                .stream()
                .map(String::trim)
                .toList();

        if (headers.stream().anyMatch(String::isBlank)
                || new HashSet<>(headers).size()
                != headers.size()) {

            throw new IllegalArgumentException(
                    "CSV headers must be nonempty and unique"
            );
        }

        for (int i = 1; i < records.size(); i++) {

            if (records.get(i).size() != headers.size()) {

                throw new IllegalArgumentException(
                        "Incorrect column count at row "
                                + (i + 1)
                );
            }
        }

        return new Table(
                headers,
                records.subList(1, records.size())
        );
    }

    private static void append(
            List<List<String>> records,
            List<String> row
    ) {

        if (row.size() > MAX_COLUMNS) {
            throw new IllegalArgumentException(
                    "CSV has too many columns"
            );
        }

        if (records.size() >= MAX_ROWS + 1) {
            throw new IllegalArgumentException(
                    "CSV exceeds 50000 data rows"
            );
        }

        records.add(row);
    }
}
