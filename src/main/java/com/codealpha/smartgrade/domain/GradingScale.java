package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.Objects;

/**
 * Immutable grade boundaries, ordered from highest to lowest.
 */
public final class GradingScale {
    private final List<GradeBand> bands;

    /**
     * Creates a grading scale with unique labels and boundaries that include zero.
     *
     * @param bands grade bands in any order
     */
    public GradingScale(List<GradeBand> bands) {
        Objects.requireNonNull(bands, "bands");
        if (bands.isEmpty()) {
            throw new IllegalArgumentException("At least one grade band is required.");
        }

        Set<String> labels = new HashSet<>();
        List<BigDecimal> boundaries = new ArrayList<>();
        for (GradeBand band : bands) {
            Objects.requireNonNull(band, "grade band");
            if (!labels.add(band.grade())) {
                throw new IllegalArgumentException("Grade labels must be unique: " + band.grade());
            }
            if (boundaries.stream().anyMatch(value -> value.compareTo(band.minimumPercent()) == 0)) {
                throw new IllegalArgumentException("Grade boundaries must be unique.");
            }
            boundaries.add(band.minimumPercent());
        }
        if (boundaries.stream().noneMatch(value -> value.compareTo(BigDecimal.ZERO) == 0)) {
            throw new IllegalArgumentException("A grading scale must include a zero boundary.");
        }

        this.bands = bands.stream()
                .sorted(Comparator.comparing(GradeBand::minimumPercent).reversed())
                .toList();
    }

    /**
     * Returns the default A+ to F grading scale.
     *
     * @return default grading scale
     */
    public static GradingScale defaults() {
        return new GradingScale(List.of(
                new GradeBand("A+", BigDecimal.valueOf(90)),
                new GradeBand("A", BigDecimal.valueOf(80)),
                new GradeBand("B", BigDecimal.valueOf(70)),
                new GradeBand("C", BigDecimal.valueOf(60)),
                new GradeBand("D", BigDecimal.valueOf(50)),
                new GradeBand("E", BigDecimal.valueOf(40)),
                new GradeBand("F", BigDecimal.ZERO)
        ));
    }

    /**
     * Returns a defensive immutable list of grade bands.
     *
     * @return grade bands from highest to lowest boundary
     */
    public List<GradeBand> bands() {
        return bands;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GradingScale scale && bands.equals(scale.bands);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bands);
    }
}
