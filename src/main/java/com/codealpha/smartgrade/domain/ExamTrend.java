package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * One examination point in a student's dated performance trend.
 *
 * @param examination exam and date
 * @param percentage result percentage, empty when incomplete
 * @param rawChangePoints change from the prior complete exam
 * @param relativeChangePoints student change minus class-average change
 */
public record ExamTrend(
        Examination examination,
        Optional<BigDecimal> percentage,
        Optional<BigDecimal> rawChangePoints,
        Optional<BigDecimal> relativeChangePoints) {
    /**
     * Validates trend fields.
     */
    public ExamTrend {
        Objects.requireNonNull(examination, "examination");
        percentage = Objects.requireNonNull(percentage, "percentage");
        rawChangePoints = Objects.requireNonNull(rawChangePoints, "rawChangePoints");
        relativeChangePoints = Objects.requireNonNull(relativeChangePoints, "relativeChangePoints");
    }
}
