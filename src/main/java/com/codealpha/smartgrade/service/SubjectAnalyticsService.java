package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkKey;
import com.codealpha.smartgrade.domain.MarkRecord;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.domain.Subject;
import com.codealpha.smartgrade.domain.SubjectStatistics;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Calculates scored-only subject statistics and explicit absent/missing counts.
 */
public final class SubjectAnalyticsService {
    private static final MathContext CALCULATION_CONTEXT = MathContext.DECIMAL128;
    private final StatisticsService statisticsService;

    /**
     * Creates the analyzer with a shared descriptive-statistics service.
     *
     * @param statisticsService statistic calculations
     */
    public SubjectAnalyticsService(StatisticsService statisticsService) {
        this.statisticsService = Objects.requireNonNull(statisticsService, "statisticsService");
    }

    /**
     * Analyzes each subject in the selected examination.
     *
     * @param data academic snapshot
     * @param examCode selected examination
     * @return subject statistics in subject-name order
     */
    
public List<SubjectStatistics> analyze(AcademicData data, String examCode) {
    Objects.requireNonNull(data, "data");
    Objects.requireNonNull(examCode, "examCode");

    List<SubjectStatistics> statistics = new ArrayList<>();

    // Analyze only subjects configured for this examination.
    for (ExamSubject examSubject : data.examSubjects()) {

        if (!examSubject.examCode().equals(examCode)) {
            continue;
        }

        Subject subject = data.subjects().stream()
                .filter(item -> item.code().equals(examSubject.subjectCode()))
                .findFirst()
                .orElse(null);

        if (subject == null) {
            continue;
        }

        List<BigDecimal> scored = new ArrayList<>();
        List<BigDecimal> percentages = new ArrayList<>();
        int absent = 0;
        int missing = 0;

        for (var student : data.students()) {
            Mark mark = findMark(
                    data,
                    student.rollNumber(),
                    examCode,
                    subject.code()
            );

            if (mark.status() == MarkStatus.SCORED) {
                scored.add(mark.score());

                percentages.add(
                        mark.score()
                                .multiply(BigDecimal.valueOf(100))
                                .divide(
                                        examSubject.maximumMarks(),
                                        CALCULATION_CONTEXT
                                )
                                .setScale(2, RoundingMode.HALF_UP)
                );

            } else if (mark.status() == MarkStatus.ABSENT) {
                absent++;
            } else {
                missing++;
            }
        }

        BigDecimal passThreshold =
                data.settings().passingRules().subjectPassPercent();

        statistics.add(new SubjectStatistics(
                subject,
                scored.size(),
                absent,
                missing,
                statisticsService.average(scored),
                statisticsService.median(scored),
                statisticsService.populationStandardDeviation(scored),
                statisticsService.passRate(percentages, passThreshold)
        ));
    }

    return statistics.stream()
            .sorted(java.util.Comparator.comparing(
                    item -> item.subject().name(),
                    String.CASE_INSENSITIVE_ORDER
            ))
            .toList();
}


    private Mark findMark(AcademicData data, String rollNumber, String examCode, String subjectCode) {
        MarkKey key = new MarkKey(rollNumber, examCode, subjectCode);
        return data.marks().stream()
                .filter(record -> record.key().equals(key))
                .map(MarkRecord::mark)
                .findFirst()
                .orElseGet(Mark::notEntered);
    }
}
