package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.ExamResultStatus;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.GradingScale;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.PassingRules;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.domain.Subject;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResultServiceTest {
    private final ResultService results = new ResultService();
    private final GradingService grading = new GradingService(GradingScale.defaults(), PassingRules.defaults());
    private final Student student = new Student("R1", "Ada");
    private final Subject math = new Subject("MATH", "Mathematics");
    private final Examination exam = new Examination("EX1", "Final", LocalDate.of(2026, 12, 1),
            BigDecimal.valueOf(100));

    @Test
    void distinguishesMissingAbsentAndARealZero() {
        ExamResult missing = calculate(Map.of());
        assertEquals(ExamResultStatus.INCOMPLETE, missing.status());
        assertTrue(missing.percentage().isEmpty());

        ExamResult zero = calculate(Map.of("MATH", Mark.scored(BigDecimal.ZERO)));
        assertEquals(ExamResultStatus.FAIL, zero.status());
        assertEquals("F", zero.grade().orElseThrow().grade());
        assertTrue(zero.allMarksScored());

        ExamResult absentAsFail = results.calculate(student, List.of(math), exam, maxima(),
                Map.of("MATH", Mark.absent()), grading, true);
        assertEquals(ExamResultStatus.FAIL, absentAsFail.status());
        assertEquals("F", absentAsFail.grade().orElseThrow().grade());
        assertFalse(absentAsFail.allMarksScored());

        ExamResult absentAsIncomplete = results.calculate(student, List.of(math), exam, maxima(),
                Map.of("MATH", Mark.absent()), grading, false);
        assertEquals(ExamResultStatus.INCOMPLETE, absentAsIncomplete.status());
        assertTrue(absentAsIncomplete.grade().isEmpty());
    }

    @Test
    void calculatesTotalsAndAppliesEverySubjectPassRule() {
        Subject science = new Subject("SCI", "Science");
        Map<String, ExamSubject> maxima = Map.of(
                "MATH", new ExamSubject("EX1", "MATH", BigDecimal.valueOf(100)),
                "SCI", new ExamSubject("EX1", "SCI", BigDecimal.valueOf(50)));
        ExamResult result = results.calculate(student, List.of(math, science), exam, maxima,
                Map.of("MATH", Mark.scored(BigDecimal.valueOf(80)),
                        "SCI", Mark.scored(BigDecimal.valueOf(19))), grading, true);

        assertEquals(new BigDecimal("99"), result.totalScore());
        assertEquals(new BigDecimal("150"), result.totalMaximum());
        assertEquals(new BigDecimal("66.00"), result.percentage().orElseThrow());
        assertEquals(ExamResultStatus.FAIL, result.status());
        assertEquals("F", result.grade().orElseThrow().grade());
    }

    @Test
    void ranksPassingResultsWithCompetitionTiesAndNoRankForFailures() {
        RankingService ranking = new RankingService();
        List<ExamResult> examResults = List.of(
                result("R1", "91", ExamResultStatus.PASS),
                result("R2", "88", ExamResultStatus.PASS),
                result("R3", "88", ExamResultStatus.PASS),
                result("R4", "85", ExamResultStatus.PASS),
                result("R5", "99", ExamResultStatus.FAIL));

        List<RankingService.RankedResult> ranked = ranking.rank(examResults);

        assertEquals(List.of(1, 2, 2, 4), ranked.stream()
                .filter(item -> item.rank().isPresent())
                .map(item -> item.rank().orElseThrow()).toList());
        RankingService.RankedResult failed = ranked.stream()
                .filter(item -> item.result().status() == ExamResultStatus.FAIL)
                .findFirst().orElseThrow();
        assertEquals("R5", failed.result().student().rollNumber());
        assertTrue(failed.rank().isEmpty());
    }

    private ExamResult calculate(Map<String, Mark> marks) {
        return results.calculate(student, List.of(math), exam, maxima(), marks, grading, true);
    }

    private Map<String, ExamSubject> maxima() {
        return Map.of("MATH", new ExamSubject("EX1", "MATH", BigDecimal.valueOf(100)));
    }

    private ExamResult result(String rollNumber, String percentage, ExamResultStatus status) {
        BigDecimal value = new BigDecimal(percentage);
        return new ExamResult(new Student(rollNumber, rollNumber), exam, value, BigDecimal.valueOf(100),
                java.util.Optional.of(value), java.util.Optional.of(grading.gradeFor(value)), status,
                status != ExamResultStatus.INCOMPLETE, Map.of());
    }
}
