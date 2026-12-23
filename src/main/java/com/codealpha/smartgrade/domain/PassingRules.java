package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Configurable subject and overall passing thresholds.
 *
 * @param subjectPassPercent minimum subject percentage
 * @param overallPassPercent minimum overall percentage
 * @param everySubjectMustPass whether failing one subject fails the overall result
 */
public record PassingRules(
        BigDecimal subjectPassPercent,
        BigDecimal overallPassPercent,
        boolean everySubjectMustPass) {
    /**
     * Validates both passing percentages.
     */
    public PassingRules {
        validatePercent(subjectPassPercent, "subjectPassPercent");
        validatePercent(overallPassPercent, "overallPassPercent");
    }

    /**
     * Returns the default 40% subject and overall thresholds.
     *
     * @return default passing rules
     */
    public static PassingRules defaults() {
        return new PassingRules(BigDecimal.valueOf(40), BigDecimal.valueOf(40), true);
    }

    private static void validatePercent(BigDecimal value, String field) {
        Objects.requireNonNull(value, field);
        if (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException(field + " must be between 0 and 100.");
        }
    }
}
