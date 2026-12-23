
package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.ExamResultStatus;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkRecord;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.domain.Subject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Builds student and class results from an immutable academic snapshot.
 */
public final class ResultQueryService {

    private final ResultService resultService;
    private final StatisticsService statisticsService;

    public ResultQueryService(
            ResultService resultService,
            StatisticsService statisticsService) {

        this.resultService = Objects.requireNonNull(
                resultService, "resultService");

        this.statisticsService = Objects.requireNonNull(
                statisticsService, "statisticsService");
    }

    /**
     * Calculates every student's result using only subjects
     * configured for the selected examination.
     */
    public List<ExamResult> resultsFor(
            AcademicData data,
            Examination examination) {

        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(examination, "examination");

        if (data.students().isEmpty()) {
            return List.of();
        }

        // Find only the subjects assigned to this examination.
        Map<String, ExamSubject> maxima = new HashMap<>();

        data.examSubjects().stream()
                .filter(item -> item.examCode().equals(examination.code()))
                .forEach(item -> maxima.put(
                        item.subjectCode(), item));

        // Resolve the configured subject codes to actual subjects.
        Map<String, Subject> subjectsByCode = new HashMap<>();

        data.subjects().forEach(subject ->
                subjectsByCode.put(subject.code(), subject));

        List<Subject> examinationSubjects = maxima.keySet()
                .stream()
                .map(code -> {
                    Subject subject = subjectsByCode.get(code);

                    if (subject == null) {
                        throw new IllegalStateException(
                                "Subject " + code
                                + " configured for examination "
                                + examination.code()
                                + " does not exist.");
                    }

                    return subject;
                })
                .sorted(java.util.Comparator.comparing(Subject::code))
                .toList();

        // No subjects configured for this examination.
        if (examinationSubjects.isEmpty()) {
            return List.of();
        }

        GradingService grading = new GradingService(
                data.settings().gradingScale(),
                data.settings().passingRules());

        return data.students().stream()
                .sorted(java.util.Comparator.comparing(
                        Student::rollNumber))
                .map(student -> {

                    Map<String, Mark> marks = new HashMap<>();

                    for (MarkRecord record : data.marks()) {

                        if (record.key().rollNumber()
                                .equals(student.rollNumber())
                                && record.key().examCode()
                                .equals(examination.code())) {

                            marks.put(
                                    record.key().subjectCode(),
                                    record.mark());
                        }
                    }

                    return resultService.calculate(
                            student,
                            examinationSubjects,
                            examination,
                            maxima,
                            marks,
                            grading,
                            data.settings().absenceCountsAsFail());
                })
                .toList();
    }

    /**
     * Calculates the class average using fully scored results.
     */
    public Optional<BigDecimal> classAverage(
            List<ExamResult> results) {

        List<BigDecimal> completeScores = results.stream()
                .filter(ExamResult::allMarksScored)
                .map(result -> result.percentage().orElseThrow())
                .toList();

        return statisticsService.average(completeScores)
                .map(value -> value.setScale(
                        2, RoundingMode.HALF_UP));
    }
}
