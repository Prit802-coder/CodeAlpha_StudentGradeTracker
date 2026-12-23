package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Score statistics and mark-state counts for one subject in one exam.
 *
 * @param subject analyzed subject
 * @param scoredCount count of numeric marks, including real zeroes
 * @param absentCount count of absent marks
 * @param missingCount count of not-entered marks
 * @param average average scored mark
 * @param median median scored mark
 * @param populationStandardDeviation population standard deviation
 * @param passRate percentage of scored students who passed
 */
public record SubjectStatistics(
        Subject subject,
        int scoredCount,
        int absentCount,
        int missingCount,
        Optional<BigDecimal> average,
        Optional<BigDecimal> median,
        Optional<BigDecimal> populationStandardDeviation,
        Optional<BigDecimal> passRate) {
    /**
     * Validates all calculated values and mark counts.
     */
    public SubjectStatistics {
        Objects.requireNonNull(subject, "subject");
        if (scoredCount < 0 || absentCount < 0 || missingCount < 0) {
            throw new IllegalArgumentException("Mark counts cannot be negative.");
        }
        average = Objects.requireNonNull(average, "average");
        median = Objects.requireNonNull(median, "median");
        populationStandardDeviation = Objects.requireNonNull(
                populationStandardDeviation, "populationStandardDeviation");
        passRate = Objects.requireNonNull(passRate, "passRate");
    }
}
