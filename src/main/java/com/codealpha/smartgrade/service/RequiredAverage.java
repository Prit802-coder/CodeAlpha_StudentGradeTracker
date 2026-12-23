package com.codealpha.smartgrade.service;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Result of calculating the average needed across uncompleted exam weights.
 *
 * @param status required, already secured, or impossible
 * @param percentage required average when status is REQUIRED
 */
public record RequiredAverage(RequiredAverageStatus status, Optional<BigDecimal> percentage) {
    /**
     * Ensures only REQUIRED outcomes contain a percentage.
     */
    public RequiredAverage {
        Objects.requireNonNull(status, "status");
        percentage = Objects.requireNonNull(percentage, "percentage");
        if ((status == RequiredAverageStatus.REQUIRED) != percentage.isPresent()) {
            throw new IllegalArgumentException("Only a required-average result has a percentage.");
        }
    }
}
