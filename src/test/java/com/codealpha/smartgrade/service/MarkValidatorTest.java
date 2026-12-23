package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.InvalidMarkException;
import com.codealpha.smartgrade.domain.Mark;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MarkValidatorTest {
    private final MarkValidator validator = new MarkValidator();

    @Test
    void acceptsZeroAndMaximumScoresAndNonScoredStates() {
        assertDoesNotThrow(() -> validator.validate(Mark.scored(new BigDecimal("0")), new BigDecimal("100")));
        assertDoesNotThrow(() -> validator.validate(Mark.scored(new BigDecimal("100.00")), new BigDecimal("100")));
        assertDoesNotThrow(() -> validator.validate(Mark.absent(), new BigDecimal("100")));
        assertDoesNotThrow(() -> validator.validate(Mark.notEntered(), new BigDecimal("100")));
    }

    @Test
    void rejectsNegativeExcessPrecisionAndOverMaximumScores() {
        assertThrows(InvalidMarkException.class,
                () -> validator.validate(Mark.scored(new BigDecimal("-0.01")), new BigDecimal("100")));
        assertThrows(InvalidMarkException.class,
                () -> validator.validate(Mark.scored(new BigDecimal("1.001")), new BigDecimal("100")));
        assertThrows(InvalidMarkException.class,
                () -> validator.validate(Mark.scored(new BigDecimal("100.01")), new BigDecimal("100")));
    }

    @Test
    void doesNotAllowLoweringMaximumBelowAnExistingScore() {
        assertThrows(InvalidMarkException.class, () -> validator.validateMaximumChange(
                new BigDecimal("49.99"), List.of(new BigDecimal("50.00"))));
        assertDoesNotThrow(() -> validator.validateMaximumChange(
                new BigDecimal("50.00"), List.of(new BigDecimal("50.00"))));
    }
}
