package com.codealpha.smartgrade.domain;

import java.util.Objects;

/**
 * A student in the single-class grade tracker.
 *
 * @param rollNumber unique student identifier
 * @param name display name
 */
public record Student(String rollNumber, String name) {
    /**
     * Validates and trims the student's identifying fields.
     */
    public Student {
        rollNumber = requireText(rollNumber, "rollNumber");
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
