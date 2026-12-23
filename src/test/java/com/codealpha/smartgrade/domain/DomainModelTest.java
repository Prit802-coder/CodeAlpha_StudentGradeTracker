package com.codealpha.smartgrade.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DomainModelTest {
    @Test
    void trimsStudentAndSubjectTextAndRejectsLineBreaks() {
        assertEquals("S1", new Student(" S1 ", " Ada Lovelace ").rollNumber());
        assertEquals("Mathematics", new Subject(" MATH ", " Mathematics ").name());
        assertThrows(IllegalArgumentException.class, () -> new Student("S1", "Ada\nLovelace"));
    }

    @Test
    void requiresUniqueGradeBoundariesAndAZeroBoundary() {
        assertThrows(IllegalArgumentException.class, () -> new GradingScale(List.of(
                new GradeBand("A", BigDecimal.valueOf(90)),
                new GradeBand("B", BigDecimal.valueOf(90)),
                new GradeBand("F", BigDecimal.ZERO))));
        assertThrows(IllegalArgumentException.class, () -> new GradingScale(List.of(
                new GradeBand("A", BigDecimal.valueOf(90)))));
    }

    @Test
    void aScoredZeroIsNotAnAbsentOrMissingMark() {
        assertEquals(MarkStatus.SCORED, Mark.scored(BigDecimal.ZERO).status());
        assertEquals(MarkStatus.ABSENT, Mark.absent().status());
        assertEquals(MarkStatus.NOT_ENTERED, Mark.notEntered().status());
        assertThrows(IllegalArgumentException.class, () -> new Mark(MarkStatus.ABSENT, BigDecimal.ZERO));
    }
}
