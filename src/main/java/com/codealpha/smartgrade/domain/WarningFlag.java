package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * One warning reason and the evidence used to create it.
 *
 * @param type warning rule that was triggered
 * @param message human-readable reason
 * @param subjectCode related subject, if any
 * @param examCode related examination, if any
 * @param currentPercent current evidence percentage
 * @param previousPercent previous evidence percentage
 */
public record WarningFlag(
        WarningFlagType type,
        String message,
        Optional<String> subjectCode,
        Optional<String> examCode,
        Optional<BigDecimal> currentPercent,
        Optional<BigDecimal> previousPercent) {
    /**
     * Validates the explanatory warning evidence.
     */
    public WarningFlag {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(message, "message");
        subjectCode = Objects.requireNonNull(subjectCode, "subjectCode");
        examCode = Objects.requireNonNull(examCode, "examCode");
        currentPercent = Objects.requireNonNull(currentPercent, "currentPercent");
        previousPercent = Objects.requireNonNull(previousPercent, "previousPercent");
    }
}
