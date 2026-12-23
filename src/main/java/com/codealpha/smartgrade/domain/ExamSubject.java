package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Maximum score assigned to one subject in one examination.
 *
 * @param examCode examination identifier
 * @param subjectCode subject identifier
 * @param maximumMarks positive maximum score
 */
public record ExamSubject(String examCode, String subjectCode, BigDecimal maximumMarks) {
    /**
     * Validates identifiers and the configured maximum.
     */
    public ExamSubject {
        examCode = requireText(examCode, "examCode");
        subjectCode = requireText(subjectCode, "subjectCode");
        Objects.requireNonNull(maximumMarks, "maximumMarks");
        if (maximumMarks.signum() <= 0 || maximumMarks.scale() > 2) {
            throw new IllegalArgumentException("Maximum marks must be positive and allow at most two decimals.");
        }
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
