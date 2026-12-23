package com.codealpha.smartgrade.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * Calculates the remaining weighted average needed to reach a target percentage.
 */
public final class RequiredAverageCalculator {
    /**
     * Calculates the required average from completed and remaining exam weights.
     *
     * @param targetPercent target overall percentage
     * @param completed completed examination components
     * @param remainingWeight total weight not yet completed
     * @return required average, already-secured status, or impossible status
     */
    public RequiredAverage calculate(
            BigDecimal targetPercent,
            List<WeightedResultService.WeightedComponent> completed,
            BigDecimal remainingWeight) {
        Objects.requireNonNull(targetPercent, "targetPercent");
        Objects.requireNonNull(completed, "completed");
        Objects.requireNonNull(remainingWeight, "remainingWeight");
        requirePercent(targetPercent, "Target");
        if (remainingWeight.signum() < 0 || remainingWeight.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Remaining weight must be between 0 and 100.");
        }

        BigDecimal completedWeight = BigDecimal.ZERO;
        BigDecimal completedContribution = BigDecimal.ZERO;
        for (WeightedResultService.WeightedComponent component : completed) {
            if (component.percentage().isEmpty()) {
                throw new IllegalArgumentException("Completed examinations must have a percentage.");
            }
            BigDecimal percentage = component.percentage().orElseThrow();
            requirePercent(percentage, "Exam");
            completedWeight = completedWeight.add(component.examination().weightPercent());
            completedContribution = completedContribution.add(
                    component.examination().weightPercent().multiply(percentage));
        }
        if (completedWeight.add(remainingWeight).compareTo(BigDecimal.valueOf(100)) != 0) {
            throw new IllegalArgumentException("Completed and remaining examination weights must total 100%.");
        }

        BigDecimal neededWeightedPoints = targetPercent.multiply(BigDecimal.valueOf(100))
                .subtract(completedContribution);
        if (neededWeightedPoints.signum() <= 0) {
            return new RequiredAverage(RequiredAverageStatus.ALREADY_SECURED, java.util.Optional.empty());
        }
        if (remainingWeight.signum() == 0) {
            return new RequiredAverage(RequiredAverageStatus.IMPOSSIBLE, java.util.Optional.empty());
        }

        BigDecimal required = neededWeightedPoints.divide(remainingWeight, 2, RoundingMode.CEILING);
        if (required.compareTo(BigDecimal.valueOf(100)) > 0) {
            return new RequiredAverage(RequiredAverageStatus.IMPOSSIBLE, java.util.Optional.empty());
        }
        return new RequiredAverage(RequiredAverageStatus.REQUIRED, java.util.Optional.of(required));
    }

    private void requirePercent(BigDecimal value, String label) {
        if (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException(label + " percentage must be between 0 and 100.");
        }
    }
}
