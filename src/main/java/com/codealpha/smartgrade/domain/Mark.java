package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * An immutable mark whose status distinguishes zero from absence and missing data.
 *
 * @param status mark state
 * @param score numeric score, present only for {@link MarkStatus#SCORED}
 */
public record Mark(MarkStatus status, BigDecimal score) {
    /**
     * Validates the relationship between a mark state and its score.
     */
    public Mark {
        Objects.requireNonNull(status, "status");
        if (status == MarkStatus.SCORED && score == null) {
            throw new IllegalArgumentException("A scored mark must have a score.");
        }
        if (status != MarkStatus.SCORED && score != null) {
            throw new IllegalArgumentException("Only a scored mark can have a score.");
        }
    }

    /**
     * Creates a scored mark, including a real score of zero.
     *
     * @param score numeric score
     * @return scored mark
     */
    public static Mark scored(BigDecimal score) {
        return new Mark(MarkStatus.SCORED, Objects.requireNonNull(score, "score"));
    }

    /**
     * Creates an absent mark.
     *
     * @return absent mark
     */
    public static Mark absent() {
        return new Mark(MarkStatus.ABSENT, null);
    }

    /**
     * Creates a mark that has not been entered.
     *
     * @return not-entered mark
     */
    public static Mark notEntered() {
        return new Mark(MarkStatus.NOT_ENTERED, null);
    }
}
