package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.ExamResultStatus;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.GradeBand;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.domain.PassingRules;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.domain.Subject;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Calculates complete exam results using all configured subjects and maxima.
 */
public final class ResultService {
    private static final MathContext CALCULATION_CONTEXT = MathContext.DECIMAL128;

    /**
     * Calculates one student's complete examination result.
     *
     * @param student student being calculated
     * @param subjects all subjects required in the examination
     * @param examination examination and date
     * @param maxima maximum marks indexed by subject code
     * @param marks current marks indexed by subject code; missing keys are NOT_ENTERED
     * @param gradingService configured grading and passing rules
     * @param absenceCountsAsFail whether absence is a zero and a failed result
     * @return calculated result
     */
    public ExamResult calculate(
            Student student,
            List<Subject> subjects,
            Examination examination,
            Map<String, ExamSubject> maxima,
            Map<String, Mark> marks,
            GradingService gradingService,
            boolean absenceCountsAsFail) {
        Objects.requireNonNull(student, "student");
        Objects.requireNonNull(subjects, "subjects");
        Objects.requireNonNull(examination, "examination");
        Objects.requireNonNull(maxima, "maxima");
        Objects.requireNonNull(marks, "marks");
        Objects.requireNonNull(gradingService, "gradingService");
        if (subjects.isEmpty()) {
            throw new IllegalArgumentException("At least one subject is required to calculate a result.");
        }

        BigDecimal totalScore = BigDecimal.ZERO;
        BigDecimal totalMaximum = BigDecimal.ZERO;
        boolean everySubjectPassed = true;
        boolean allMarksScored = true;
        boolean hasAbsence = false;
        boolean hasNotEntered = false;
        List<Mark> allMarks = new ArrayList<>();
        Map<String, Mark> resultMarks = new HashMap<>();

        for (Subject subject : subjects) {
            ExamSubject examSubject = maxima.get(subject.code());
            if (examSubject == null
                    || !examSubject.examCode().equals(examination.code())
                    || !examSubject.subjectCode().equals(subject.code())) {
                throw new IllegalArgumentException(
                        "A maximum is required for subject " + subject.code() + " in " + examination.code() + ".");
            }
            Mark mark = marks.getOrDefault(subject.code(), Mark.notEntered());
            resultMarks.put(subject.code(), mark);
            allMarks.add(mark);
            totalMaximum = totalMaximum.add(examSubject.maximumMarks());

            if (mark.status() == MarkStatus.SCORED) {
                totalScore = totalScore.add(mark.score());
                BigDecimal subjectPercentage = mark.score()
                        .multiply(BigDecimal.valueOf(100))
                        .divide(examSubject.maximumMarks(), CALCULATION_CONTEXT);
                everySubjectPassed &= gradingService.subjectPasses(subjectPercentage);
            } else if (mark.status() == MarkStatus.ABSENT) {
                hasAbsence = true;
                allMarksScored = false;
                everySubjectPassed = false;
            } else {
                hasNotEntered = true;
                allMarksScored = false;
                everySubjectPassed = false;
            }
        }

        if (hasNotEntered || (hasAbsence && !absenceCountsAsFail)) {
            return new ExamResult(student, examination, totalScore, totalMaximum,
                    Optional.empty(), Optional.empty(), ExamResultStatus.INCOMPLETE,
                    false, resultMarks);
        }

        BigDecimal percentage = totalScore.multiply(BigDecimal.valueOf(100))
                .divide(totalMaximum, CALCULATION_CONTEXT);
        boolean passes = gradingService.passes(percentage, everySubjectPassed, allMarks, absenceCountsAsFail);
        Optional<GradeBand> grade = gradingService.gradeForResult(
                percentage, true, hasAbsence, absenceCountsAsFail, everySubjectPassed);
        return new ExamResult(
                student,
                examination,
                totalScore,
                totalMaximum,
                Optional.of(gradingService.roundedPercentage(percentage)),
                grade,
                passes ? ExamResultStatus.PASS : ExamResultStatus.FAIL,
                allMarksScored,
                resultMarks);
    }
}
