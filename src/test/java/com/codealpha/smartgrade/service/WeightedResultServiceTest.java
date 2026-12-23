package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.Examination;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeightedResultServiceTest {
    private final WeightedResultService service = new WeightedResultService();

    @Test
    void calculatesWeightedExamAverageAndRequiresAllWeights() {
        List<WeightedResultService.WeightedComponent> components = List.of(
                component("I", 20, "70"),
                component("M", 30, "80"),
                component("F", 50, "90"));

        assertEquals(new BigDecimal("83.00"), service.overallFinal(components).orElseThrow());
        assertThrows(IllegalArgumentException.class,
                () -> service.overallFinal(components.subList(0, 2)));
    }

    @Test
    void incompleteResultsRemainIncompleteAndSubjectMustExistInEveryWeightedExam() {
        assertTrue(service.overallFinal(List.of(
                component("I", 50, "70"), component("F", 50, null))).isEmpty());

        Examination first = exam("I", 50);
        Examination second = exam("F", 50);
        assertThrows(IllegalArgumentException.class, () -> service.subjectFinal("MATH",
                List.of(first, second),
                Map.of("I", Map.of("MATH", Optional.of(BigDecimal.valueOf(80))))));
    }

    @Test
    void calculatesRequiredAverageAndClassifiesImpossibleTargets() {
        List<WeightedResultService.WeightedComponent> completed = List.of(
                component("I", 20, "70"), component("M", 30, "60"));
        RequiredAverageCalculator calculator = new RequiredAverageCalculator();

        assertEquals(new BigDecimal("56.00"), calculator.calculate(
                BigDecimal.valueOf(60), completed, BigDecimal.valueOf(50)).percentage().orElseThrow());
        assertEquals(RequiredAverageStatus.ALREADY_SECURED, calculator.calculate(
                BigDecimal.valueOf(30), completed, BigDecimal.valueOf(50)).status());
        assertEquals(RequiredAverageStatus.IMPOSSIBLE, calculator.calculate(
                BigDecimal.valueOf(100), completed, BigDecimal.valueOf(50)).status());
    }

    private WeightedResultService.WeightedComponent component(String code, int weight, String percentage) {
        return new WeightedResultService.WeightedComponent(
                exam(code, weight),
                percentage == null ? Optional.empty() : Optional.of(new BigDecimal(percentage)));
    }

    private Examination exam(String code, int weight) {
        return new Examination(code, code, LocalDate.of(2026, 12, 1), BigDecimal.valueOf(weight));
    }
}
