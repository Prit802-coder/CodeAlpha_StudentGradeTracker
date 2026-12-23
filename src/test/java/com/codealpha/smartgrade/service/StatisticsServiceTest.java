package com.codealpha.smartgrade.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatisticsServiceTest {
    private final StatisticsService service = new StatisticsService();

    @Test
    void calculatesRequiredDescriptiveStatistics() {
        List<BigDecimal> values = List.of(
                new BigDecimal("35"), new BigDecimal("62"), new BigDecimal("68"),
                new BigDecimal("71"), new BigDecimal("94"));

        assertEquals(0, service.average(values).orElseThrow().compareTo(new BigDecimal("66")));
        assertEquals(0, service.median(values).orElseThrow().compareTo(new BigDecimal("68")));
        assertEquals(0, service.lowest(values).orElseThrow().compareTo(new BigDecimal("35")));
        assertEquals(0, service.highest(values).orElseThrow().compareTo(new BigDecimal("94")));
        assertEquals(0, service.populationStandardDeviation(values).orElseThrow()
                .setScale(2, java.math.RoundingMode.HALF_UP).compareTo(new BigDecimal("18.92")));
    }

    @Test
    void emptyDataHasNoStatisticsAndPassRateUsesScoredValues() {
        assertTrue(service.average(List.of()).isEmpty());
        assertTrue(service.median(List.of()).isEmpty());
        assertTrue(service.populationStandardDeviation(List.of()).isEmpty());
        assertTrue(service.passRate(List.of(), BigDecimal.valueOf(40)).isEmpty());
        assertEquals(new BigDecimal("66.67"), service.passRate(
                List.of(new BigDecimal("0"), new BigDecimal("40"), new BigDecimal("60")),
                BigDecimal.valueOf(40)).orElseThrow());
    }
}
