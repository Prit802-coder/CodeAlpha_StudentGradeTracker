package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Persisted grading, passing and explainable early-warning configuration.
 *
 * @param gradingScale grade boundaries
 * @param passingRules subject and overall pass rules
 * @param absenceCountsAsFail whether absence contributes zero and fails
 * @param nearPassWindowPercent warning range above the overall pass mark
 * @param relativeDropThresholdPercent decline relative to class trend that triggers a warning
 * @param weakSubjectThresholdPercent threshold below which a subject exam is weak
 * @param weakSubjectExamCount number of weak scored exams required
 * @param weakSubjectWindow number of recent scored exams to examine
 */
public record ApplicationSettings(
        GradingScale gradingScale,
        PassingRules passingRules,
        boolean absenceCountsAsFail,
        BigDecimal nearPassWindowPercent,
        BigDecimal relativeDropThresholdPercent,
        BigDecimal weakSubjectThresholdPercent,
        int weakSubjectExamCount,
        int weakSubjectWindow) {
    /**
     * Validates percentages and the weak-subject detection window.
     */
    public ApplicationSettings {
        Objects.requireNonNull(gradingScale, "gradingScale");
        Objects.requireNonNull(passingRules, "passingRules");
        validatePercent(nearPassWindowPercent, "nearPassWindowPercent");
        validatePercent(relativeDropThresholdPercent, "relativeDropThresholdPercent");
        validatePercent(weakSubjectThresholdPercent, "weakSubjectThresholdPercent");
        if (weakSubjectExamCount < 1 || weakSubjectWindow < weakSubjectExamCount) {
            throw new IllegalArgumentException("Weak-subject exam counts must be positive and fit the window.");
        }
    }

    /**
     * Creates defaults from the SmartGrade calculation specification.
     *
     * @return default academic settings
     */
    public static ApplicationSettings defaults() {
        return new ApplicationSettings(
                GradingScale.defaults(),
                PassingRules.defaults(),
                true,
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(50),
                2,
                3);
    }

    private static void validatePercent(BigDecimal value, String field) {
        Objects.requireNonNull(value, field);
        if (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException(field + " must be between 0 and 100.");
        }
    }
}
