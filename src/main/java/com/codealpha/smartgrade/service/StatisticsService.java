package com.codealpha.smartgrade.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Calculates descriptive statistics using population standard deviation.
 */
public final class StatisticsService {
    private static final MathContext CALCULATION_CONTEXT = MathContext.DECIMAL128;

    /**
     * Calculates the arithmetic mean, or empty when no values were scored.
     *
     * @param values numeric observations
     * @return mean, if any values exist
     */
    public Optional<BigDecimal> average(Collection<BigDecimal> values) {
        List<BigDecimal> checked = checkedValues(values);
        if (checked.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal sum = checked.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return Optional.of(sum.divide(BigDecimal.valueOf(checked.size()), CALCULATION_CONTEXT));
    }

    /**
     * Returns the lowest observation, or empty when no values were scored.
     *
     * @param values numeric observations
     * @return minimum value
     */
    public Optional<BigDecimal> lowest(Collection<BigDecimal> values) {
        return checkedValues(values).stream().min(Comparator.naturalOrder());
    }

    /**
     * Returns the highest observation, or empty when no values were scored.
     *
     * @param values numeric observations
     * @return maximum value
     */
    public Optional<BigDecimal> highest(Collection<BigDecimal> values) {
        return checkedValues(values).stream().max(Comparator.naturalOrder());
    }

    /**
     * Calculates the median, or empty when no values were scored.
     *
     * @param values numeric observations
     * @return median value
     */
    public Optional<BigDecimal> median(Collection<BigDecimal> values) {
        List<BigDecimal> sorted = checkedValues(values);
        if (sorted.isEmpty()) {
            return Optional.empty();
        }
        sorted.sort(Comparator.naturalOrder());
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 1) {
            return Optional.of(sorted.get(middle));
        }
        return Optional.of(sorted.get(middle - 1).add(sorted.get(middle))
                .divide(BigDecimal.valueOf(2), CALCULATION_CONTEXT));
    }

    /**
     * Calculates population standard deviation, or empty when no values exist.
     *
     * @param values numeric observations
     * @return population standard deviation
     */
    public Optional<BigDecimal> populationStandardDeviation(Collection<BigDecimal> values) {
        List<BigDecimal> checked = checkedValues(values);
        Optional<BigDecimal> average = average(checked);
        if (average.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal squaredDifferenceTotal = checked.stream()
                .map(value -> value.subtract(average.get()).pow(2))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal variance = squaredDifferenceTotal.divide(
                BigDecimal.valueOf(checked.size()), CALCULATION_CONTEXT);
        return Optional.of(variance.sqrt(CALCULATION_CONTEXT));
    }

    /**
     * Calculates the percentage of observations at or above the pass threshold.
     *
     * @param values scored values
     * @param passThreshold inclusive minimum passing value
     * @return pass rate as a percentage, or empty for an empty class
     */
    public Optional<BigDecimal> passRate(Collection<BigDecimal> values, BigDecimal passThreshold) {
        Objects.requireNonNull(passThreshold, "passThreshold");
        List<BigDecimal> checked = checkedValues(values);
        if (checked.isEmpty()) {
            return Optional.empty();
        }
        long passed = checked.stream().filter(value -> value.compareTo(passThreshold) >= 0).count();
        return Optional.of(BigDecimal.valueOf(passed)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(checked.size()), CALCULATION_CONTEXT)
                .setScale(2, RoundingMode.HALF_UP));
    }

    private List<BigDecimal> checkedValues(Collection<BigDecimal> values) {
        Objects.requireNonNull(values, "values");
        List<BigDecimal> checked = new ArrayList<>(values.size());
        for (BigDecimal value : values) {
            checked.add(Objects.requireNonNull(value, "statistic value"));
        }
        return checked;
    }
}
