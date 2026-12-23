package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * A named grade that applies at or above its minimum percentage.
 *
 * @param grade grade label
 * @param minimumPercent inclusive lower boundary
 */
public record GradeBand(String grade, BigDecimal minimumPercent) {
    /**
     * Validates a grade label and its percentage boundary.
     */
    public GradeBand {
        Objects.requireNonNull(grade, "grade");
        grade = grade.trim();
        if (grade.isEmpty()) {
            throw new IllegalArgumentException("Grade label must not be blank.");
        }
        Objects.requireNonNull(minimumPercent, "minimumPercent");
        if (minimumPercent.signum() < 0 || minimumPercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Grade boundary must be between 0 and 100.");
        }
    }
}
