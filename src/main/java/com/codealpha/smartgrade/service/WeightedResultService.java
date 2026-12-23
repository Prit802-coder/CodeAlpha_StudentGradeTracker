package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.Examination;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Calculates final percentages from examination weights that total 100%.
 */
public final class WeightedResultService {
    private static final MathContext CALCULATION_CONTEXT = MathContext.DECIMAL128;

    /**
     * Calculates a weighted final percentage, or empty when any component is incomplete.
     *
     * @param components examination percentages and configured weights
     * @return weighted percentage rounded to two decimal places
     */
    public Optional<BigDecimal> overallFinal(List<WeightedComponent> components) {
        return weightedPercentage(components);
    }

    /**
     * Calculates one subject's weighted final after confirming it exists in each exam.
     *
     * @param subjectCode subject whose final percentage is requested
     * @param examinations weighted examinations
     * @param subjectPercentages percentages indexed by exam code and subject code
     * @return subject final percentage, or empty when one exam result is incomplete
     */
    public Optional<BigDecimal> subjectFinal(
            String subjectCode,
            List<Examination> examinations,
            Map<String, Map<String, Optional<BigDecimal>>> subjectPercentages) {
        Objects.requireNonNull(subjectCode, "subjectCode");
        Objects.requireNonNull(examinations, "examinations");
        Objects.requireNonNull(subjectPercentages, "subjectPercentages");
        List<WeightedComponent> components = examinations.stream()
                .map(examination -> {
                    Map<String, Optional<BigDecimal>> subjects = subjectPercentages.get(examination.code());
                    if (subjects == null || !subjects.containsKey(subjectCode)) {
                        throw new IllegalArgumentException("Subject " + subjectCode
                                + " must exist in weighted examination " + examination.code() + ".");
                    }
                    return new WeightedComponent(examination, subjects.get(subjectCode));
                })
                .toList();
        return weightedPercentage(components);
    }

    private Optional<BigDecimal> weightedPercentage(List<WeightedComponent> components) {
        Objects.requireNonNull(components, "components");
        if (components.isEmpty()) {
            throw new IllegalArgumentException("At least one weighted examination is required.");
        }
        BigDecimal totalWeight = BigDecimal.ZERO;
        BigDecimal weightedTotal = BigDecimal.ZERO;
        boolean incomplete = false;
        for (WeightedComponent component : components) {
            Objects.requireNonNull(component, "component");
            totalWeight = totalWeight.add(component.examination().weightPercent());
            if (component.percentage().isEmpty()) {
                incomplete = true;
            } else {
                BigDecimal percentage = component.percentage().orElseThrow();
                if (percentage.signum() < 0 || percentage.compareTo(BigDecimal.valueOf(100)) > 0) {
                    throw new IllegalArgumentException("Exam percentage must be between 0 and 100.");
                }
                weightedTotal = weightedTotal.add(
                        component.examination().weightPercent().multiply(percentage));
            }
        }
        if (totalWeight.compareTo(BigDecimal.valueOf(100)) != 0) {
            throw new IllegalArgumentException("Examination weights must total 100%.");
        }
        if (incomplete) {
            return Optional.empty();
        }
        return Optional.of(weightedTotal.divide(BigDecimal.valueOf(100), CALCULATION_CONTEXT)
                .setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * One examination and its optional result percentage.
     *
     * @param examination examination and configured weight
     * @param percentage empty for an incomplete result
     */
    public record WeightedComponent(Examination examination, Optional<BigDecimal> percentage) {
        /**
         * Validates the examination and optional percentage.
         */
        public WeightedComponent {
            Objects.requireNonNull(examination, "examination");
            Objects.requireNonNull(percentage, "percentage");
        }
    }
}
