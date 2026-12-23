package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.GradeBand;
import com.codealpha.smartgrade.domain.GradingScale;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.PassingRules;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradingServiceTest {
    private final GradingService service =
            new GradingService(GradingScale.defaults(), PassingRules.defaults());

    @Test
    void appliesRoundedGradeBoundaries() {
        assertEquals("F", service.gradeFor(new BigDecimal("39.99")).grade());
        assertEquals("E", service.gradeFor(new BigDecimal("40")).grade());
        assertEquals("A", service.gradeFor(new BigDecimal("89.99")).grade());
        assertEquals("A+", service.gradeFor(new BigDecimal("90")).grade());
        assertEquals(new BigDecimal("90.00"), service.roundedPercentage(new BigDecimal("89.995")));
    }

    @Test
    void distinguishesMissingAbsentAndRealZeroMarks() {
        assertTrue(service.gradeForResult(new BigDecimal("0"), true, false, true).isPresent());
        assertTrue(service.gradeForResult(new BigDecimal("75"), true, true, true)
                .map(GradeBand::grade).filter("F"::equals).isPresent());
        assertTrue(service.gradeForResult(new BigDecimal("75"), true, true, false).isEmpty());
        assertTrue(service.gradeForResult(new BigDecimal("75"), false, false, true).isEmpty());
        assertFalse(service.passes(new BigDecimal("0"), false, List.of(Mark.scored(BigDecimal.ZERO)), true));
        assertFalse(service.passes(new BigDecimal("75"), true,
                List.of(Mark.absent()), true));
        assertFalse(service.passes(new BigDecimal("75"), true,
                List.of(Mark.notEntered()), true));
    }

    @Test
    void honorsTheEverySubjectMustPassRule() {
        assertFalse(service.passes(new BigDecimal("80"), false,
                List.of(Mark.scored(new BigDecimal("80"))), true));
        assertEquals("F", service.gradeForResult(
                new BigDecimal("80"), true, false, true, false).orElseThrow().grade());

        GradingService configurable = new GradingService(
                GradingScale.defaults(), new PassingRules(
                BigDecimal.valueOf(40), BigDecimal.valueOf(40), false));
        assertTrue(configurable.passes(new BigDecimal("80"), false,
                List.of(Mark.scored(new BigDecimal("80"))), true));
    }
}
