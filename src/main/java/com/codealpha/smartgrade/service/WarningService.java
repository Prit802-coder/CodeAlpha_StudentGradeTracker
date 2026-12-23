package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.ExamResultStatus;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkKey;
import com.codealpha.smartgrade.domain.MarkRecord;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.domain.StudentWarning;
import com.codealpha.smartgrade.domain.Subject;
import com.codealpha.smartgrade.domain.WarningFlag;
import com.codealpha.smartgrade.domain.WarningFlagType;
import com.codealpha.smartgrade.domain.WarningStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Applies deterministic warning rules and retains the evidence for each flag.
 */
public final class WarningService {
    private final ResultQueryService resultQueryService;

    /**
     * Creates a warning analyzer using shared exam calculations.
     *
     * @param resultQueryService result calculations
     */
    public WarningService(ResultQueryService resultQueryService) {
        this.resultQueryService = Objects.requireNonNull(resultQueryService, "resultQueryService");
    }

    /**
     * Assesses every student and returns HIGH, WATCH, CLEAR or NOT_ASSESSED.
     *
     * @param data academic snapshot and warning settings
     * @return student warning assessments ordered by severity then name
     */
    public List<StudentWarning> assess(AcademicData data) {
        List<StudentWarning> warnings = data.students().stream()
                .map(student -> assessStudent(data, student))
                .sorted(Comparator.comparingInt((StudentWarning warning) -> severityOrder(warning.status()))
                        .thenComparing(warning -> warning.student().name(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        return warnings;
    }

    private StudentWarning assessStudent(AcademicData data, Student student) {
        List<WarningFlag> flags = new ArrayList<>();
        List<Examination> exams = data.examinations().stream()
                .sorted(Comparator.comparing(Examination::date).thenComparing(Examination::code))
                .toList();
        if (exams.isEmpty()) {
            return new StudentWarning(student, WarningStatus.NOT_ASSESSED, List.of());
        }

        Examination latestExam = exams.get(exams.size() - 1);
        List<ExamResult> latestResults = resultQueryService.resultsFor(data, latestExam);
        ExamResult latest = latestResults.stream()
                .filter(result -> result.student().rollNumber().equals(student.rollNumber()))
                .findFirst().orElse(null);
        boolean hasMeasuredData = false;
        for (MarkRecord record : data.marks()) {
            if (record.key().rollNumber().equals(student.rollNumber())
                    && record.mark().status() == MarkStatus.SCORED) {
                hasMeasuredData = true;
                break;
            }
        }
        if (latest != null) {
            hasMeasuredData |= latest.percentage().isPresent();
            addLatestExamFlags(data, student, latestExam, latest, flags);
        }
        addRelativeDropFlag(data, student, exams, flags);
        addWeakSubjectFlags(data, student, exams, flags);

        if (!hasMeasuredData && flags.isEmpty()) {
            return new StudentWarning(student, WarningStatus.NOT_ASSESSED, List.of());
        }
        boolean failedSubject = flags.stream().anyMatch(flag -> flag.type() == WarningFlagType.FAILED_SUBJECT);
        WarningStatus status = failedSubject || flags.size() >= 2
                ? WarningStatus.HIGH
                : flags.isEmpty() ? WarningStatus.CLEAR : WarningStatus.WATCH;
        return new StudentWarning(student, status, flags);
    }

    private void addLatestExamFlags(
            AcademicData data,
            Student student,
            Examination examination,
            ExamResult result,
            List<WarningFlag> flags) {
        BigDecimal subjectPass = data.settings().passingRules().subjectPassPercent();
        for (Subject subject : data.subjects()) {

        Mark mark = result.subjectMarks().get(subject.code());

        // Skip subjects that are not configured for this examination.
        if (mark == null) {
            continue;
        }

        boolean failed = mark.status() == MarkStatus.ABSENT
                && data.settings().absenceCountsAsFail();
            Optional<BigDecimal> percentage = Optional.empty();
            if (mark.status() == MarkStatus.SCORED
                    && hasMaximum(data, examination, subject)) {
                ExamSubject maximum = findMaximum(data, examination, subject);
                BigDecimal value = mark.score().multiply(BigDecimal.valueOf(100))
                        .divide(maximum.maximumMarks(), 8, RoundingMode.HALF_UP)
                        .setScale(2, RoundingMode.HALF_UP);
                percentage = Optional.of(value);
                failed = value.compareTo(subjectPass) < 0;
            }
            if (failed) {
                String evidence = percentage.map(value -> value.toPlainString() + "%")
                        .orElse("Absent");
                flags.add(new WarningFlag(WarningFlagType.FAILED_SUBJECT,
                        subject.name() + " failed in " + examination.name() + " (" + evidence + ").",
                        Optional.of(subject.code()), Optional.of(examination.code()), percentage, Optional.empty()));
            }
        }

        if (result.status() != ExamResultStatus.INCOMPLETE) {
            BigDecimal pass = data.settings().passingRules().overallPassPercent();
            BigDecimal upper = pass.add(data.settings().nearPassWindowPercent()).min(BigDecimal.valueOf(100));
            BigDecimal current = result.percentage().orElseThrow();
            if (current.compareTo(pass) >= 0 && current.compareTo(upper) <= 0) {
                flags.add(new WarningFlag(WarningFlagType.NEAR_PASS,
                        "Overall result is " + current.toPlainString() + "%, within "
                                + data.settings().nearPassWindowPercent().toPlainString()
                                + " points above the " + pass.toPlainString() + "% pass mark.",
                        Optional.empty(), Optional.of(examination.code()),
                        Optional.of(current), Optional.of(pass)));
            }
        }
    }

    private void addRelativeDropFlag(
            AcademicData data, Student student, List<Examination> exams, List<WarningFlag> flags) {
        List<ExamResult> eligible = new ArrayList<>();
        List<Optional<BigDecimal>> classAverages = new ArrayList<>();
        List<Examination> eligibleExams = new ArrayList<>();
        for (Examination exam : exams) {
            List<ExamResult> results = resultQueryService.resultsFor(data, exam);
            results.stream()
                    .filter(result -> result.student().rollNumber().equals(student.rollNumber()))
                    .filter(ExamResult::allMarksScored)
                    .findFirst()
                    .ifPresent(result -> {
                        eligible.add(result);
                        eligibleExams.add(exam);
                        classAverages.add(resultQueryService.classAverage(results));
                    });
        }
        if (eligible.size() < 2) {
            return;
        }
        int last = eligible.size() - 1;
        if (classAverages.get(last).isEmpty() || classAverages.get(last - 1).isEmpty()) {
            return;
        }
        BigDecimal studentChange = eligible.get(last).percentage().orElseThrow()
                .subtract(eligible.get(last - 1).percentage().orElseThrow());
        BigDecimal classChange = classAverages.get(last).orElseThrow()
                .subtract(classAverages.get(last - 1).orElseThrow());
        BigDecimal relativeChange = studentChange.subtract(classChange).setScale(2, RoundingMode.HALF_UP);
        if (relativeChange.compareTo(data.settings().relativeDropThresholdPercent().negate()) <= 0) {
            flags.add(new WarningFlag(WarningFlagType.RELATIVE_DROP,
                    "Performance fell " + relativeChange.abs().toPlainString()
                            + " points relative to the class between "
                            + eligibleExams.get(last - 1).name() + " and " + eligibleExams.get(last).name() + ".",
                    Optional.empty(), Optional.of(eligibleExams.get(last).code()),
                    eligible.get(last).percentage(), eligible.get(last - 1).percentage()));
        }
    }

    private void addWeakSubjectFlags(
            AcademicData data, Student student, List<Examination> exams, List<WarningFlag> flags) {
        int window = data.settings().weakSubjectWindow();
        int needed = data.settings().weakSubjectExamCount();
        BigDecimal threshold = data.settings().weakSubjectThresholdPercent();
        List<Examination> recentFirst = exams.stream()
                .sorted(Comparator.comparing(Examination::date).thenComparing(Examination::code).reversed())
                .toList();
        for (Subject subject : data.subjects()) {
            List<WeakScore> scored = new ArrayList<>();
            for (Examination exam : recentFirst) {
                Mark mark = findMark(data, student, exam, subject);
                if (mark.status() == MarkStatus.SCORED) {
                    if (!hasMaximum(data, exam, subject)) {
                        continue;
                    }
                    ExamSubject maximum = findMaximum(data, exam, subject);
                    BigDecimal percentage = mark.score().multiply(BigDecimal.valueOf(100))
                            .divide(maximum.maximumMarks(), 8, RoundingMode.HALF_UP)
                            .setScale(2, RoundingMode.HALF_UP);
                    scored.add(new WeakScore(exam, percentage));
                    if (scored.size() == window) {
                        break;
                    }
                }
            }
            if (scored.size() < needed) {
                continue;
            }
            long weakCount = scored.stream().filter(score -> score.percentage().compareTo(threshold) < 0).count();
            if (weakCount >= needed) {
                WeakScore latest = scored.get(0);
                flags.add(new WarningFlag(WarningFlagType.WEAK_SUBJECT,
                        subject.name() + " was below " + threshold.toPlainString() + "% in "
                                + weakCount + " of the last " + scored.size() + " scored exams.",
                        Optional.of(subject.code()), Optional.of(latest.examination().code()),
                        Optional.of(latest.percentage()), Optional.empty()));
            }
        }
    }

    private Mark findMark(AcademicData data, Student student, Examination examination, Subject subject) {
        MarkKey key = new MarkKey(student.rollNumber(), examination.code(), subject.code());
        return data.marks().stream()
                .filter(record -> record.key().equals(key))
                .map(MarkRecord::mark)
                .findFirst()
                .orElseGet(Mark::notEntered);
    }

    private ExamSubject findMaximum(AcademicData data, Examination examination, Subject subject) {
        return data.examSubjects().stream()
                .filter(item -> item.examCode().equals(examination.code()))
                .filter(item -> item.subjectCode().equals(subject.code()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No maximum is configured for " + subject.code() + " in " + examination.code() + "."));
    }

    private boolean hasMaximum(AcademicData data, Examination examination, Subject subject) {
        return data.examSubjects().stream()
                .anyMatch(item -> item.examCode().equals(examination.code())
                        && item.subjectCode().equals(subject.code()));
    }

    private int severityOrder(WarningStatus status) {
        return switch (status) {
            case HIGH -> 0;
            case WATCH -> 1;
            case CLEAR -> 2;
            case NOT_ASSESSED -> 3;
        };
    }

    private record WeakScore(Examination examination, BigDecimal percentage) {
    }
}
