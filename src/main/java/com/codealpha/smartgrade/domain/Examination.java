package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * An examination, its calendar date and its share of a weighted final result.
 *
 * @param code unique examination code
 * @param name display name
 * @param date examination date
 * @param weightPercent contribution to a weighted result, from 0 to 100
 */
public record Examination(String code, String name, LocalDate date, BigDecimal weightPercent) {
    /**
     * Validates the examination identity, date and weight.
     */
    public Examination {
        code = requireText(code, "code");
        name = requireText(name, "name");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(weightPercent, "weightPercent");
        if (weightPercent.signum() < 0 || weightPercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Examination weight must be between 0 and 100.");
        }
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
