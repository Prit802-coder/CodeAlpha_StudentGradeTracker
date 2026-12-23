package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.InvalidMarkException;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkStatus;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Validates marks against the configured maximum for an exam and subject.
 */
public final class MarkValidator {
    /**
     * Validates the mark value and the applicable maximum.
     *
     * @param mark mark to validate
     * @param maximum maximum score for the subject in the examination
     */
    public void validate(Mark mark, BigDecimal maximum) {
        Objects.requireNonNull(mark, "mark");
        if (maximum == null || maximum.signum() <= 0 || maximum.scale() > 2) {
            throw new InvalidMarkException("Maximum marks must be positive and allow at most two decimals.");
        }
        if (mark.status() != MarkStatus.SCORED) {
            return;
        }

        BigDecimal score = mark.score();
        if (score.signum() < 0) {
            throw new InvalidMarkException("Score cannot be negative.");
        }
        if (score.scale() > 2) {
            throw new InvalidMarkException("Score can have at most two decimal places.");
        }
        if (score.compareTo(maximum) > 0) {
            throw new InvalidMarkException("Score cannot exceed the maximum of " + maximum + ".");
        }
    }

    /**
     * Validates a proposed maximum before it replaces an existing maximum.
     *
     * @param newMaximum proposed maximum
     * @param existingScores scores already recorded for the exam and subject
     */
    public void validateMaximumChange(BigDecimal newMaximum, Iterable<BigDecimal> existingScores) {
        Objects.requireNonNull(existingScores, "existingScores");
        if (newMaximum == null || newMaximum.signum() <= 0 || newMaximum.scale() > 2) {
            throw new InvalidMarkException("Maximum marks must be positive and allow at most two decimals.");
        }
        for (BigDecimal score : existingScores) {
            if (score != null && score.compareTo(newMaximum) > 0) {
                throw new InvalidMarkException(
                        "Maximum marks cannot be lowered below an existing score of " + score + ".");
            }
        }
    }
}
