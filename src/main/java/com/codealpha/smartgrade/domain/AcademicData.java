package com.codealpha.smartgrade.domain;

import java.util.List;
import java.util.Objects;

/**
 * Immutable snapshot of the records persisted by SmartGrade.
 *
 * @param students students in the class
 * @param subjects configured subjects
 * @param examinations configured examinations
 * @param examSubjects maximum marks for examination subjects
 * @param marks current mark states
 * @param markHistory saved mark changes
 */
public record AcademicData(
        List<Student> students,
        List<Subject> subjects,
        List<Examination> examinations,
        List<ExamSubject> examSubjects,
        List<MarkRecord> marks,
        List<MarkHistoryEntry> markHistory,
        ApplicationSettings settings) {
    /**
     * Copies all collections to prevent later caller mutation.
     */
    public AcademicData {
        students = List.copyOf(Objects.requireNonNull(students, "students"));
        subjects = List.copyOf(Objects.requireNonNull(subjects, "subjects"));
        examinations = List.copyOf(Objects.requireNonNull(examinations, "examinations"));
        examSubjects = List.copyOf(Objects.requireNonNull(examSubjects, "examSubjects"));
        marks = List.copyOf(Objects.requireNonNull(marks, "marks"));
        markHistory = List.copyOf(Objects.requireNonNull(markHistory, "markHistory"));
        Objects.requireNonNull(settings, "settings");
    }

    /**
     * Creates a snapshot with default grading and warning settings.
     *
     * @param students students in the class
     * @param subjects configured subjects
     * @param examinations configured examinations
     * @param examSubjects maximum marks for examination subjects
     * @param marks current mark states
     * @param markHistory saved mark changes
     */
    public AcademicData(
            List<Student> students,
            List<Subject> subjects,
            List<Examination> examinations,
            List<ExamSubject> examSubjects,
            List<MarkRecord> marks,
            List<MarkHistoryEntry> markHistory) {
        this(students, subjects, examinations, examSubjects, marks, markHistory, ApplicationSettings.defaults());
    }

    /**
     * Creates an empty academic data snapshot.
     *
     * @return empty snapshot
     */
    public static AcademicData empty() {
        return new AcademicData(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                ApplicationSettings.defaults());
    }
}
