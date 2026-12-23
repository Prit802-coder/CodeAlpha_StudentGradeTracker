package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ApplicationSettings;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkChangeSource;
import com.codealpha.smartgrade.domain.MarkHistoryEntry;
import com.codealpha.smartgrade.domain.MarkKey;
import com.codealpha.smartgrade.domain.MarkRecord;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.domain.Subject;
import com.codealpha.smartgrade.repository.DataRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;

/**
 * Coordinates academic records and persists each accepted change as one snapshot.
 *
 * <p>The current snapshot changes only after its repository save succeeds, so an
 * I/O failure never presents unsaved data as committed.</p>
 */
public final class AcademicService {
    private final DataRepository repository;
    private final MarkValidator markValidator = new MarkValidator();
    private AcademicData data;

    /**
     * Loads the initial dataset through the supplied repository.
     *
     * @param repository persistence boundary
     */
    public AcademicService(DataRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
        data = repository.load();
    }

    /**
     * Returns the latest immutable academic snapshot.
     *
     * @return current data
     */
    public synchronized AcademicData snapshot() {
        return data;
    }

    /**
     * Saves grading, passing and warning configuration.
     *
     * @param settings replacement application settings
     */
    public synchronized void updateSettings(ApplicationSettings settings) {
        Objects.requireNonNull(settings, "settings");
        persist(new AcademicData(data.students(), data.subjects(), data.examinations(),
                data.examSubjects(), data.marks(), data.markHistory(), settings));
    }

    /**
     * Finds students whose normalized names match, without blocking duplicates.
     *
     * @param name name to compare
     * @param excludedRollNumber roll number to omit during an edit; may be null
     * @return matching students, sorted by name
     */
    public synchronized List<Student> possibleDuplicateNames(String name, String excludedRollNumber) {
        String normalized = normalizeName(name);
        return data.students().stream()
                .filter(student -> !student.rollNumber().equals(excludedRollNumber))
                .filter(student -> normalizeName(student.name()).equals(normalized))
                .sorted(Comparator.comparing(Student::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * Adds a student if the roll number is unique.
     *
     * @param student student to add
     * @throws IllegalArgumentException if the roll number is already in use
     */
    public synchronized void addStudent(Student student) {
        Objects.requireNonNull(student, "student");
        requireUnique(student.rollNumber(),
                data.students().stream().map(Student::rollNumber).toList(), "roll number");
        List<Student> students = new ArrayList<>(data.students());
        students.add(student);
        persist(copy(data, students, null, null, null, null, null));
    }

    /**
     * Updates a student's name while preserving the roll number as the stable key.
     *
     * @param rollNumber existing unique roll number
     * @param replacement replacement student data with the same roll number
     */
    public synchronized void updateStudent(String rollNumber, Student replacement) {
        Objects.requireNonNull(replacement, "replacement");
        if (!replacement.rollNumber().equals(rollNumber)) {
            throw new IllegalArgumentException("A student's roll number cannot be changed after creation.");
        }
        List<Student> students = new ArrayList<>(data.students());
        int index = indexOfStudent(rollNumber);
        students.set(index, replacement);
        persist(copy(data, students, null, null, null, null, null));
    }

    /**
     * Counts marks that would be removed with a student.
     *
     * @param rollNumber student identifier
     * @return number of current mark entries
     */
    public synchronized int studentMarkCount(String rollNumber) {
        return (int) data.marks().stream()
                .filter(record -> record.key().rollNumber().equals(rollNumber)).count();
    }

    /**
     * Deletes a student and current marks while retaining audit history.
     *
     * @param rollNumber student identifier
     * @return number of current mark entries removed
     */
    public synchronized int deleteStudent(String rollNumber) {
        int removed = studentMarkCount(rollNumber);
        List<Student> students = data.students().stream()
                .filter(student -> !student.rollNumber().equals(rollNumber)).toList();
        if (students.size() == data.students().size()) {
            throw new IllegalArgumentException("Unknown student roll number: " + rollNumber);
        }
        List<MarkRecord> marks = data.marks().stream()
                .filter(record -> !record.key().rollNumber().equals(rollNumber)).toList();
        persist(copy(data, students, null, null, null, marks, null));
        return removed;
    }

    /**
     * Adds a subject with a unique subject code.
     *
     * @param subject subject to add
     */
    public synchronized void addSubject(Subject subject) {
        Objects.requireNonNull(subject, "subject");
        requireUnique(subject.code(), data.subjects().stream().map(Subject::code).toList(), "subject code");
        List<Subject> subjects = new ArrayList<>(data.subjects());
        subjects.add(subject);
        persist(copy(data, null, subjects, null, null, null, null));
    }

    /**
     * Replaces a subject's display name without changing its code.
     *
     * @param code existing subject code
     * @param replacement replacement subject
     */
    public synchronized void updateSubject(String code, Subject replacement) {
        Objects.requireNonNull(replacement, "replacement");
        if (!replacement.code().equals(code)) {
            throw new IllegalArgumentException("A subject code cannot be changed after creation.");
        }
        List<Subject> subjects = new ArrayList<>(data.subjects());
        subjects.set(indexOfSubject(code), replacement);
        persist(copy(data, null, subjects, null, null, null, null));
    }

    /**
     * Counts marks that would be removed with a subject.
     *
     * @param code subject identifier
     * @return number of current mark entries
     */
    public synchronized int subjectMarkCount(String code) {
        return (int) data.marks().stream()
                .filter(record -> record.key().subjectCode().equals(code)).count();
    }

    /**
     * Deletes a subject, its exam maxima and current marks, retaining history.
     *
     * @param code subject identifier
     * @return number of current mark entries removed
     */
    public synchronized int deleteSubject(String code) {
        if (data.subjects().stream().noneMatch(subject -> subject.code().equals(code))) {
            throw new IllegalArgumentException("Unknown subject code: " + code);
        }
        int removed = subjectMarkCount(code);
        List<Subject> subjects = data.subjects().stream()
                .filter(subject -> !subject.code().equals(code)).toList();
        List<ExamSubject> examSubjects = data.examSubjects().stream()
                .filter(item -> !item.subjectCode().equals(code)).toList();
        List<MarkRecord> marks = data.marks().stream()
                .filter(record -> !record.key().subjectCode().equals(code)).toList();
        persist(copy(data, null, subjects, null, examSubjects, marks, null));
        return removed;
    }

    /**
     * Adds an examination with a unique examination code.
     *
     * @param examination examination to add
     */
    public synchronized void addExamination(Examination examination) {
        Objects.requireNonNull(examination, "examination");
        requireUnique(examination.code(),
                data.examinations().stream().map(Examination::code).toList(), "examination code");
        List<Examination> examinations = new ArrayList<>(data.examinations());
        examinations.add(examination);
        persist(copy(data, null, null, examinations, null, null, null));
    }

    /**
     * Updates examination details without changing its code.
     *
     * @param code existing examination code
     * @param replacement replacement examination
     */
    public synchronized void updateExamination(String code, Examination replacement) {
        Objects.requireNonNull(replacement, "replacement");
        if (!replacement.code().equals(code)) {
            throw new IllegalArgumentException("An examination code cannot be changed after creation.");
        }
        List<Examination> examinations = new ArrayList<>(data.examinations());
        examinations.set(indexOfExamination(code), replacement);
        persist(copy(data, null, null, examinations, null, null, null));
    }

    /**
     * Counts marks that would be removed with an examination.
     *
     * @param code examination identifier
     * @return number of current mark entries
     */
    public synchronized int examinationMarkCount(String code) {
        return (int) data.marks().stream()
                .filter(record -> record.key().examCode().equals(code)).count();
    }

    /**
     * Deletes an examination, its maxima and current marks, retaining history.
     *
     * @param code examination identifier
     * @return number of current mark entries removed
     */
    public synchronized int deleteExamination(String code) {
        if (data.examinations().stream().noneMatch(exam -> exam.code().equals(code))) {
            throw new IllegalArgumentException("Unknown examination code: " + code);
        }
        int removed = examinationMarkCount(code);
        List<Examination> examinations = data.examinations().stream()
                .filter(exam -> !exam.code().equals(code)).toList();
        List<ExamSubject> examSubjects = data.examSubjects().stream()
                .filter(item -> !item.examCode().equals(code)).toList();
        List<MarkRecord> marks = data.marks().stream()
                .filter(record -> !record.key().examCode().equals(code)).toList();
        persist(copy(data, null, null, examinations, examSubjects, marks, null));
        return removed;
    }

    /**
     * Creates or updates the maximum for an exam and subject.
     *
     * @param replacement new exam-subject maximum
     */
    public synchronized void setExamSubject(ExamSubject replacement) {
        Objects.requireNonNull(replacement, "replacement");
        requireExamSubjectReferences(replacement);
        List<BigDecimal> scores = data.marks().stream()
                .filter(record -> record.key().examCode().equals(replacement.examCode()))
                .filter(record -> record.key().subjectCode().equals(replacement.subjectCode()))
                .filter(record -> record.mark().status() == MarkStatus.SCORED)
                .map(record -> record.mark().score()).toList();
        markValidator.validateMaximumChange(replacement.maximumMarks(), scores);
        List<ExamSubject> examSubjects = new ArrayList<>(data.examSubjects());
        int index = indexOfExamSubject(replacement.examCode(), replacement.subjectCode());
        if (index < 0) {
            examSubjects.add(replacement);
        } else {
            examSubjects.set(index, replacement);
        }
        persist(copy(data, null, null, null, examSubjects, null, null));
    }

    /**
     * Records and saves a mark change together with its audit entry.
     *
     * @param key student, examination and subject key
     * @param mark replacement state
     * @param source manual entry or CSV import
     * @return true if a new value was saved
     */
    public synchronized boolean setMark(MarkKey key, Mark mark, MarkChangeSource source) {
        return setMarks(Map.of(key, mark), source) > 0;
    }

    /**
     * Validates and saves a set of marks as one persistent change.
     *
     * @param replacements new mark states indexed by identity
     * @param source manual entry or CSV import
     * @return number of changed marks saved
     */
    public synchronized int setMarks(Map<MarkKey, Mark> replacements, MarkChangeSource source) {
        Objects.requireNonNull(replacements, "replacements");
        Objects.requireNonNull(source, "source");
        if (replacements.isEmpty()) {
            return 0;
        }

        for (Map.Entry<MarkKey, Mark> entry : replacements.entrySet()) {
            MarkKey key = Objects.requireNonNull(entry.getKey(), "mark key");
            Mark mark = Objects.requireNonNull(entry.getValue(), "mark");
            requireStudent(key.rollNumber());
            markValidator.validate(mark, findExamSubject(key.examCode(), key.subjectCode()).maximumMarks());
        }

        List<MarkRecord> marks = new ArrayList<>(data.marks());
        List<MarkHistoryEntry> history = new ArrayList<>(data.markHistory());
        int changed = 0;
        Instant changedAt = Instant.now();
        for (Map.Entry<MarkKey, Mark> entry : new LinkedHashMap<>(replacements).entrySet()) {
            MarkKey key = entry.getKey();
            Mark replacement = entry.getValue();
            int index = indexOfMark(key);
            Mark oldMark = index < 0 ? Mark.notEntered() : marks.get(index).mark();
            if (marksEquivalent(oldMark, replacement)) {
                continue;
            }
            MarkRecord record = new MarkRecord(key, replacement);
            if (index < 0) {
                marks.add(record);
            } else {
                marks.set(index, record);
            }
            history.add(new MarkHistoryEntry(changedAt, key, oldMark, replacement, source));
            changed++;
        }
        if (changed > 0) {
            persist(copy(data, null, null, null, null, marks, history));
        }
        return changed;
    }

    /**
     * Returns the stored mark or NOT_ENTERED when a mark has not been saved.
     *
     * @param key mark identity
     * @return saved mark state
     */
    public synchronized Mark markFor(MarkKey key) {
        int index = indexOfMark(key);
        return index < 0 ? Mark.notEntered() : data.marks().get(index).mark();
    }

    /**
     * Filters students by case-insensitive roll number or name substring.
     *
     * @param query search text
     * @return matching students sorted by name
     */
    public synchronized List<Student> searchStudents(String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return data.students().stream()
                .filter(student -> student.rollNumber().toLowerCase(Locale.ROOT).contains(normalized)
                        || student.name().toLowerCase(Locale.ROOT).contains(normalized))
                .sorted(Comparator.comparing(Student::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Student::rollNumber))
                .toList();
    }

    private void persist(AcademicData replacement) {
        repository.save(replacement);
        data = replacement;
    }

    private AcademicData copy(
            AcademicData current,
            List<Student> students,
            List<Subject> subjects,
            List<Examination> examinations,
            List<ExamSubject> examSubjects,
            List<MarkRecord> marks,
            List<MarkHistoryEntry> history) {
        return new AcademicData(
                students == null ? current.students() : students,
                subjects == null ? current.subjects() : subjects,
                examinations == null ? current.examinations() : examinations,
                examSubjects == null ? current.examSubjects() : examSubjects,
                marks == null ? current.marks() : marks,
                history == null ? current.markHistory() : history,
                current.settings());
    }

    private String normalizeName(String name) {
        Objects.requireNonNull(name, "name");
        return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private void requireUnique(String value, List<String> existing, String field) {
        if (existing.contains(value)) {
            throw new IllegalArgumentException("Duplicate " + field + ": " + value);
        }
    }

    private int indexOfStudent(String rollNumber) {
        for (int index = 0; index < data.students().size(); index++) {
            if (data.students().get(index).rollNumber().equals(rollNumber)) {
                return index;
            }
        }
        throw new IllegalArgumentException("Unknown student roll number: " + rollNumber);
    }

    private int indexOfSubject(String code) {
        for (int index = 0; index < data.subjects().size(); index++) {
            if (data.subjects().get(index).code().equals(code)) {
                return index;
            }
        }
        throw new IllegalArgumentException("Unknown subject code: " + code);
    }

    private int indexOfExamination(String code) {
        for (int index = 0; index < data.examinations().size(); index++) {
            if (data.examinations().get(index).code().equals(code)) {
                return index;
            }
        }
        throw new IllegalArgumentException("Unknown examination code: " + code);
    }

    private int indexOfExamSubject(String examCode, String subjectCode) {
        for (int index = 0; index < data.examSubjects().size(); index++) {
            ExamSubject item = data.examSubjects().get(index);
            if (item.examCode().equals(examCode) && item.subjectCode().equals(subjectCode)) {
                return index;
            }
        }
        return -1;
    }

    private int indexOfMark(MarkKey key) {
        for (int index = 0; index < data.marks().size(); index++) {
            if (data.marks().get(index).key().equals(key)) {
                return index;
            }
        }
        return -1;
    }

    private void requireStudent(String rollNumber) {
        indexOfStudent(rollNumber);
    }

    private ExamSubject findExamSubject(String examCode, String subjectCode) {
        int index = indexOfExamSubject(examCode, subjectCode);
        if (index < 0) {
            throw new IllegalArgumentException(
                    "No maximum is configured for " + subjectCode + " in examination " + examCode + ".");
        }
        return data.examSubjects().get(index);
    }

    private void requireExamSubjectReferences(ExamSubject item) {
        if (data.examinations().stream().noneMatch(exam -> exam.code().equals(item.examCode()))) {
            throw new IllegalArgumentException("Unknown examination code: " + item.examCode());
        }
        if (data.subjects().stream().noneMatch(subject -> subject.code().equals(item.subjectCode()))) {
            throw new IllegalArgumentException("Unknown subject code: " + item.subjectCode());
        }
    }

    private boolean marksEquivalent(Mark first, Mark second) {
        if (first.status() != second.status()) {
            return false;
        }
        return first.score() == null || first.score().compareTo(second.score()) == 0;
    }
}
