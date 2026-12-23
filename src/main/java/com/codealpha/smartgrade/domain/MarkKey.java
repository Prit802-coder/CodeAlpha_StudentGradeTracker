package com.codealpha.smartgrade.domain;

import java.util.Objects;

/**
 * Uniquely identifies one student's mark for an examination subject.
 *
 * @param rollNumber student identifier
 * @param examCode examination identifier
 * @param subjectCode subject identifier
 */
public record MarkKey(String rollNumber, String examCode, String subjectCode) {
    /**
     * Validates the identifiers used as a mark key.
     */
    public MarkKey {
        rollNumber = requireText(rollNumber, "rollNumber");
        examCode = requireText(examCode, "examCode");
        subjectCode = requireText(subjectCode, "subjectCode");
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        String normalized = value.trim();
        if (normalized.isEmpty() || normalized.indexOf('\n') >= 0 || normalized.indexOf('\r') >= 0) {
            throw new IllegalArgumentException(field + " must be non-blank and contain no line breaks.");
        }
        return normalized;
    }
}
