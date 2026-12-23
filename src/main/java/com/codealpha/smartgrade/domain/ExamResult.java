package com.codealpha.smartgrade.domain;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Calculated examination result for one student.
 *
 * @param student student whose marks were calculated
 * @param examination examination being reported
 * @param totalScore scored marks plus absent-as-zero marks
 * @param totalMaximum sum of configured subject maxima
 * @param percentage empty when the result is incomplete
 * @param grade empty when the result is incomplete
 * @param status pass, fail or incomplete
 * @param allMarksScored true only when each subject has a numeric score
 * @param subjectMarks marks used to calculate the result
 */
public record ExamResult(
        Student student,
        Examination examination,
        BigDecimal totalScore,
        BigDecimal totalMaximum,
        Optional<BigDecimal> percentage,
        Optional<GradeBand> grade,
        ExamResultStatus status,
        boolean allMarksScored,
        Map<String, Mark> subjectMarks) {
    /**
     * Validates required fields and copies the subject mark map.
     */
    public ExamResult {
        Objects.requireNonNull(student, "student");
        Objects.requireNonNull(examination, "examination");
        Objects.requireNonNull(totalScore, "totalScore");
        Objects.requireNonNull(totalMaximum, "totalMaximum");
        percentage = Objects.requireNonNull(percentage, "percentage");
        grade = Objects.requireNonNull(grade, "grade");
        Objects.requireNonNull(status, "status");
        subjectMarks = Map.copyOf(Objects.requireNonNull(subjectMarks, "subjectMarks"));
        if (status == ExamResultStatus.INCOMPLETE && (percentage.isPresent() || grade.isPresent())) {
            throw new IllegalArgumentException("Incomplete results cannot have a percentage or grade.");
        }
        if (status != ExamResultStatus.INCOMPLETE && (percentage.isEmpty() || grade.isEmpty())) {
            throw new IllegalArgumentException("Complete results must have a percentage and grade.");
        }
    }
}
