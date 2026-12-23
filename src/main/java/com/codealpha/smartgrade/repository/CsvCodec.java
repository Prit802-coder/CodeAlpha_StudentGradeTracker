package com.codealpha.smartgrade.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Reads and writes one physical CSV record with RFC-style quote escaping.
 */
public final class CsvCodec {
    private CsvCodec() {
    }

    /**
     * Encodes fields as one UTF-8 CSV record.
     *
     * @param fields values for the record; null is treated as an empty cell
     * @return encoded record without a line terminator
     */
    public static String encodeRecord(List<String> fields) {
        Objects.requireNonNull(fields, "fields");
        List<String> encoded = new ArrayList<>(fields.size());
        for (String raw : fields) {
            String field = raw == null ? "" : raw;
            if (field.indexOf('\n') >= 0 || field.indexOf('\r') >= 0) {
                throw new IllegalArgumentException("CSV fields cannot contain line breaks.");
            }
            if (field.indexOf(',') >= 0 || field.indexOf('"') >= 0) {
                encoded.add("\"" + field.replace("\"", "\"\"") + "\"");
            } else {
                encoded.add(field);
            }
        }
        return String.join(",", encoded);
    }

    /**
     * Parses one physical CSV record.
     *
     * @param record line without a line terminator
     * @return parsed cells, retaining empty cells
     * @throws IllegalArgumentException if quotes or separators are malformed
     */
    public static List<String> parseRecord(String record) {
        Objects.requireNonNull(record, "record");
        if (record.indexOf('\n') >= 0 || record.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("CSV records cannot contain line breaks.");
        }

        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        boolean quoteClosed = false;
        for (int index = 0; index < record.length(); index++) {
            char current = record.charAt(index);
            if (quoted) {
                if (current == '"') {
                    if (index + 1 < record.length() && record.charAt(index + 1) == '"') {
                        field.append('"');
                        index++;
                    } else {
                        quoted = false;
                        quoteClosed = true;
                    }
                } else {
                    field.append(current);
                }
            } else if (current == ',') {
                fields.add(field.toString());
                field.setLength(0);
                quoteClosed = false;
            } else if (current == '"' && field.isEmpty() && !quoteClosed) {
                quoted = true;
            } else if (quoteClosed) {
                throw new IllegalArgumentException("Unexpected text after a closing quote.");
            } else if (current == '"') {
                throw new IllegalArgumentException("A quote inside an unquoted field must be escaped.");
            } else {
                field.append(current);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Quoted field was not closed.");
        }
        fields.add(field.toString());
        return List.copyOf(fields);
    }
}
