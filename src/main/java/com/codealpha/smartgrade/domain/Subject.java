package com.codealpha.smartgrade.domain;

import java.util.Objects;

/**
 * A subject taught to every student in the class.
 *
 * @param code unique subject code
 * @param name subject name
 */
public record Subject(String code, String name) {
    /**
     * Validates and trims the subject fields.
     */
    public Subject {
        code = requireText(code, "code");
        name = requireText(name, "name");
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank.");
        }
        if (normalized.indexOf('\n') >= 0 || normalized.indexOf('\r') >= 0) {
            throw new IllegalArgumentException(field + " must not contain line breaks.");
        }
        return normalized;
    }
}
