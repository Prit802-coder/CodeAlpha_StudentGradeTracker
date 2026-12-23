package com.codealpha.smartgrade.repository;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ApplicationSettings;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.GradeBand;
import com.codealpha.smartgrade.domain.GradingScale;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkChangeSource;
import com.codealpha.smartgrade.domain.MarkHistoryEntry;
import com.codealpha.smartgrade.domain.MarkKey;
import com.codealpha.smartgrade.domain.MarkRecord;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.domain.PassingRules;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.domain.Subject;
import com.codealpha.smartgrade.service.MarkValidator;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Persists the complete academic dataset as UTF-8 CSV files.
 *
 * <p>Each file is replaced atomically where the filesystem supports it. A marker
 * remains if a multi-file save is interrupted so callers can offer recovery.</p>
 */
public final class CsvDataRepository implements DataRepository {
    private static final String SAVE_MARKER = ".save-in-progress";
    private static final int BACKUP_LIMIT = 5;
    private static final List<String> DATA_FILES = List.of(
            "students.csv", "subjects.csv", "examinations.csv",
            "exam_subjects.csv", "marks.csv", "history.csv", "settings.csv");
    private static final List<String> STUDENT_HEADER = List.of("rollNumber", "name");
    private static final List<String> SUBJECT_HEADER = List.of("code", "name");
    private static final List<String> EXAM_HEADER = List.of("code", "name", "date", "weightPercent");
    private static final List<String> EXAM_SUBJECT_HEADER = List.of("examCode", "subjectCode", "maximumMarks");
    private static final List<String> MARK_HEADER = List.of("rollNumber", "examCode", "subjectCode", "status", "score");
    private static final List<String> HISTORY_HEADER = List.of(
            "changedAt", "rollNumber", "examCode", "subjectCode",
            "oldStatus", "oldScore", "newStatus", "newScore", "source");
    private static final List<String> SETTINGS_HEADER = List.of("category", "key", "value");

    private final Path dataDirectory;
    private final Path backupDirectory;
    private final MarkValidator markValidator = new MarkValidator();

    /**
     * Creates a CSV repository rooted at the provided data folder.
     *
     * @param dataDirectory folder containing the CSV data files
     */
    public CsvDataRepository(Path dataDirectory) {
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory")
                .toAbsolutePath().normalize();
        Path parent = this.dataDirectory.getParent();
        if (parent == null) {
            throw new IllegalArgumentException("Data folder must have a parent directory.");
        }
        backupDirectory = parent.resolve("backups");
    }

    @Override
    public AcademicData load() {
        if (hasInterruptedSave()) {
            throw new InterruptedSaveException();
        }

        List<String> problems = new ArrayList<>();
        boolean hasAnyDataFile = DATA_FILES.stream().anyMatch(file -> Files.exists(dataDirectory.resolve(file)));
        List<Student> students = readTable("students.csv", STUDENT_HEADER, problems,
                row -> new Student(cell(row, 0), cell(row, 1)));
        List<Subject> subjects = readTable("subjects.csv", SUBJECT_HEADER, problems,
                row -> new Subject(cell(row, 0), cell(row, 1)));
        List<Examination> examinations = readTable("examinations.csv", EXAM_HEADER, problems,
                row -> new Examination(cell(row, 0), cell(row, 1),
                        LocalDate.parse(cell(row, 2)), decimal(row, 3)));
        List<ExamSubject> examSubjects = readTable(
                "exam_subjects.csv", EXAM_SUBJECT_HEADER, problems,
                row -> new ExamSubject(cell(row, 0), cell(row, 1), decimal(row, 2)));
        List<MarkRecord> marks = readTable("marks.csv", MARK_HEADER, problems, this::parseMarkRecord);
        List<MarkHistoryEntry> history = readTable(
                "history.csv", HISTORY_HEADER, problems, this::parseHistoryEntry);
        List<SettingRow> settingRows = readTable(
                "settings.csv", SETTINGS_HEADER, problems,
                row -> new SettingRow(cell(row, 0), cell(row, 1), cell(row, 2)));
        ApplicationSettings settings = parseSettings(settingRows, problems);

        checkUnique(students, Student::rollNumber, "students.csv", problems);
        checkUnique(subjects, Subject::code, "subjects.csv", problems);
        checkUnique(examinations, Examination::code, "examinations.csv", problems);
        checkUnique(examSubjects,
                item -> new ExamSubjectIdentity(item.examCode(), item.subjectCode()),
                "exam_subjects.csv", problems);
        checkUnique(marks, MarkRecord::key, "marks.csv", problems);
        if (hasAnyDataFile) {
            for (String fileName : DATA_FILES) {
                if (!Files.exists(dataDirectory.resolve(fileName))) {
                    problems.add(fileName + ": required data file is missing");
                }
            }
        }
        validateReferences(students, subjects, examinations, examSubjects, marks, problems);

        if (!problems.isEmpty()) {
            throw new DataLoadException(problems);
        }
        return new AcademicData(students, subjects, examinations, examSubjects, marks, history, settings);
    }

    @Override
    public void save(AcademicData data) {
        Objects.requireNonNull(data, "data");
        validateSnapshot(data);
        try {
            Files.createDirectories(dataDirectory);
            if (Files.exists(dataDirectory.resolve(SAVE_MARKER))) {
                throw new InterruptedSaveException();
            }
            if (containsAnyFiles(dataDirectory)) {
                createBackup();
            }
            Files.writeString(dataDirectory.resolve(SAVE_MARKER), Instant.now().toString(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);

            writeTable("students.csv", STUDENT_HEADER, data.students().stream()
                    .map(student -> List.of(student.rollNumber(), student.name())).toList());
            writeTable("subjects.csv", SUBJECT_HEADER, data.subjects().stream()
                    .map(subject -> List.of(subject.code(), subject.name())).toList());
            writeTable("examinations.csv", EXAM_HEADER, data.examinations().stream()
                    .map(exam -> List.of(exam.code(), exam.name(), exam.date().toString(),
                            exam.weightPercent().toPlainString())).toList());
            writeTable("exam_subjects.csv", EXAM_SUBJECT_HEADER, data.examSubjects().stream()
                    .map(item -> List.of(item.examCode(), item.subjectCode(),
                            item.maximumMarks().toPlainString())).toList());
            writeTable("marks.csv", MARK_HEADER, data.marks().stream()
                    .map(this::markFields).toList());
            writeTable("history.csv", HISTORY_HEADER, data.markHistory().stream()
                    .map(this::historyFields).toList());
            writeTable("settings.csv", SETTINGS_HEADER, settingsFields(data.settings()));
            Files.delete(dataDirectory.resolve(SAVE_MARKER));
        } catch (InterruptedSaveException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw new DataAccessException(
                    "Could not safely save SmartGrade data. Close CSV files in Excel if open. "
                            + "If saving had started, a recovery marker was kept.",
                    exception);
        }
    }

    /**
     * Checks whether a prior save left a recovery marker.
     *
     * @return true when loading must wait for recovery
     */
    public boolean hasInterruptedSave() {
        return Files.exists(dataDirectory.resolve(SAVE_MARKER));
    }

    /**
     * Lists available automatic backups, newest first.
     *
     * @return immutable paths to existing backup archives
     */
    public List<Path> backups() {
        if (!Files.isDirectory(backupDirectory)) {
            return List.of();
        }
        try (var files = Files.list(backupDirectory)) {
            return files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().startsWith("smartgrade-backup-"))
                    .filter(path -> path.getFileName().toString().endsWith(".zip"))
                    .sorted(Comparator.comparing(this::lastModified).reversed())
                    .toList();
        } catch (IOException exception) {
            throw new DataAccessException("Could not list SmartGrade backups.", exception);
        }
    }

    /**
     * Restores the latest complete backup and clears the interrupted-save marker.
     *
     * @throws DataAccessException when no usable backup exists or restore fails
     */
    public void restoreLatestBackup() {
        List<Path> available = backups();
        if (available.isEmpty()) {
            throw new DataAccessException("No SmartGrade backup is available to restore.");
        }
        Path staging = null;
        try {
            Files.createDirectories(dataDirectory);
            Path parent = dataDirectory.getParent();
            staging = Files.createTempDirectory(parent, ".smartgrade-recovery-");
            try (ZipInputStream input = new ZipInputStream(Files.newInputStream(available.get(0)))) {
                ZipEntry entry;
                while ((entry = input.getNextEntry()) != null) {
                    Path destination = staging.resolve(entry.getName()).normalize();
                    if (!destination.startsWith(staging)) {
                        throw new DataAccessException("Backup contains an invalid file path.");
                    }
                    if (entry.isDirectory()) {
                        Files.createDirectories(destination);
                    } else {
                        Files.createDirectories(destination.getParent());
                        Files.copy(input, destination);
                    }
                    input.closeEntry();
                }
            }

            for (String fileName : DATA_FILES) {
                Path restoredFile = staging.resolve(fileName);
                if (!Files.isRegularFile(restoredFile)) {
                    throw new DataAccessException("Backup is incomplete; " + fileName + " is missing.");
                }
            }
            for (String fileName : DATA_FILES) {
                replaceFile(staging.resolve(fileName), dataDirectory.resolve(fileName));
            }
            Files.deleteIfExists(dataDirectory.resolve(SAVE_MARKER));
        } catch (IOException exception) {
            throw new DataAccessException("Could not restore the latest SmartGrade backup.", exception);
        } finally {
            if (staging != null) {
                deleteTree(staging);
            }
        }
    }

    private MarkRecord parseMarkRecord(List<String> row) {
        MarkStatus status = MarkStatus.valueOf(cell(row, 3));
        String score = cell(row, 4);
        Mark mark = status == MarkStatus.SCORED
                ? Mark.scored(parseDecimal(score))
                : markForStatus(status);
        return new MarkRecord(new MarkKey(cell(row, 0), cell(row, 1), cell(row, 2)), mark);
    }

    private MarkHistoryEntry parseHistoryEntry(List<String> row) {
        MarkStatus oldStatus = row.get(4).isEmpty() ? null : MarkStatus.valueOf(cell(row, 4));
        Mark oldMark = oldStatus == null ? null
                : oldStatus == MarkStatus.SCORED ? Mark.scored(parseDecimal(cell(row, 5)))
                : markForStatus(oldStatus);
        MarkStatus newStatus = MarkStatus.valueOf(cell(row, 6));
        Mark newMark = newStatus == MarkStatus.SCORED
                ? Mark.scored(parseDecimal(cell(row, 7)))
                : markForStatus(newStatus);
        return new MarkHistoryEntry(
                Instant.parse(cell(row, 0)),
                new MarkKey(cell(row, 1), cell(row, 2), cell(row, 3)),
                oldMark,
                newMark,
                MarkChangeSource.valueOf(cell(row, 8)));
    }

    private Mark markForStatus(MarkStatus status) {
        return switch (status) {
            case ABSENT -> Mark.absent();
            case NOT_ENTERED -> Mark.notEntered();
            case SCORED -> throw new IllegalArgumentException("A scored mark must include a score.");
        };
    }

    private ApplicationSettings parseSettings(List<SettingRow> rows, List<String> problems) {
        if (rows.isEmpty()) {
            return ApplicationSettings.defaults();
        }
        Map<String, String> general = new HashMap<>();
        List<GradeBand> bands = new ArrayList<>();
        Set<String> gradeLabels = new HashSet<>();
        for (SettingRow row : rows) {
            if (row.category().equals("general")) {
                if (general.putIfAbsent(row.key(), row.value()) != null) {
                    problems.add("settings.csv: duplicate setting " + row.key());
                }
            } else if (row.category().equals("grade")) {
                if (!gradeLabels.add(row.key())) {
                    problems.add("settings.csv: duplicate grade " + row.key());
                }
                try {
                    bands.add(new GradeBand(row.key(), parseDecimal(row.value())));
                } catch (RuntimeException exception) {
                    problems.add("settings.csv: invalid grade " + row.key() + ": " + safeMessage(exception));
                }
            } else {
                problems.add("settings.csv: unknown settings category " + row.category());
            }
        }

        try {
            ApplicationSettings defaults = ApplicationSettings.defaults();
            GradingScale gradingScale = bands.isEmpty() ? defaults.gradingScale() : new GradingScale(bands);
            PassingRules passingRules = new PassingRules(
                    decimalSetting(general, "subjectPassPercent",
                            defaults.passingRules().subjectPassPercent()),
                    decimalSetting(general, "overallPassPercent",
                            defaults.passingRules().overallPassPercent()),
                    booleanSetting(general, "everySubjectMustPass",
                            defaults.passingRules().everySubjectMustPass()));
            return new ApplicationSettings(
                    gradingScale,
                    passingRules,
                    booleanSetting(general, "absenceCountsAsFail", defaults.absenceCountsAsFail()),
                    decimalSetting(general, "nearPassWindowPercent", defaults.nearPassWindowPercent()),
                    decimalSetting(general, "relativeDropThresholdPercent",
                            defaults.relativeDropThresholdPercent()),
                    decimalSetting(general, "weakSubjectThresholdPercent",
                            defaults.weakSubjectThresholdPercent()),
                    integerSetting(general, "weakSubjectExamCount", defaults.weakSubjectExamCount()),
                    integerSetting(general, "weakSubjectWindow", defaults.weakSubjectWindow()));
        } catch (RuntimeException exception) {
            problems.add("settings.csv: " + safeMessage(exception));
            return ApplicationSettings.defaults();
        }
    }

    private List<List<String>> settingsFields(ApplicationSettings settings) {
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("general", "absenceCountsAsFail", Boolean.toString(settings.absenceCountsAsFail())));
        rows.add(List.of("general", "subjectPassPercent",
                settings.passingRules().subjectPassPercent().toPlainString()));
        rows.add(List.of("general", "overallPassPercent",
                settings.passingRules().overallPassPercent().toPlainString()));
        rows.add(List.of("general", "everySubjectMustPass",
                Boolean.toString(settings.passingRules().everySubjectMustPass())));
        rows.add(List.of("general", "nearPassWindowPercent", settings.nearPassWindowPercent().toPlainString()));
        rows.add(List.of("general", "relativeDropThresholdPercent",
                settings.relativeDropThresholdPercent().toPlainString()));
        rows.add(List.of("general", "weakSubjectThresholdPercent",
                settings.weakSubjectThresholdPercent().toPlainString()));
        rows.add(List.of("general", "weakSubjectExamCount", Integer.toString(settings.weakSubjectExamCount())));
        rows.add(List.of("general", "weakSubjectWindow", Integer.toString(settings.weakSubjectWindow())));
        for (GradeBand band : settings.gradingScale().bands()) {
            rows.add(List.of("grade", band.grade(), band.minimumPercent().toPlainString()));
        }
        return rows;
    }

    private BigDecimal decimalSetting(Map<String, String> values, String key, BigDecimal fallback) {
        return values.containsKey(key) ? parseDecimal(values.get(key)) : fallback;
    }

    private boolean booleanSetting(Map<String, String> values, String key, boolean fallback) {
        if (!values.containsKey(key)) {
            return fallback;
        }
        String value = values.get(key);
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException("Setting " + key + " must be true or false.");
        }
        return Boolean.parseBoolean(value);
    }

    private int integerSetting(Map<String, String> values, String key, int fallback) {
        try {
            return values.containsKey(key) ? Integer.parseInt(values.get(key)) : fallback;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Setting " + key + " must be a whole number.", exception);
        }
    }

    private <T> List<T> readTable(
            String fileName,
            List<String> expectedHeader,
            List<String> problems,
            RowParser<T> parser) {
        Path file = dataDirectory.resolve(fileName);
        if (!Files.exists(file)) {
            return List.of();
        }

        List<T> result = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null) {
                problems.add(fileName + ":1: missing header row");
                return result;
            }
            List<String> parsedHeader;
            try {
                parsedHeader = CsvCodec.parseRecord(header);
            } catch (RuntimeException exception) {
                problems.add(fileName + ":1: " + safeMessage(exception));
                return result;
            }
            if (!parsedHeader.equals(expectedHeader)) {
                problems.add(fileName + ":1: unexpected header; expected "
                        + CsvCodec.encodeRecord(expectedHeader));
                return result;
            }

            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                try {
                    List<String> row = CsvCodec.parseRecord(line);
                    if (row.size() != expectedHeader.size()) {
                        throw new IllegalArgumentException(
                                "expected " + expectedHeader.size() + " fields but found " + row.size());
                    }
                    result.add(parser.parse(row));
                } catch (RuntimeException exception) {
                    problems.add(fileName + ":" + lineNumber + ": " + safeMessage(exception));
                }
            }
        } catch (IOException | RuntimeException exception) {
            problems.add(fileName + ": " + safeMessage(exception));
        }
        return result;
    }

    private void validateSnapshot(AcademicData data) {
        List<String> problems = new ArrayList<>();
        checkUnique(data.students(), Student::rollNumber, "students.csv", problems);
        checkUnique(data.subjects(), Subject::code, "subjects.csv", problems);
        checkUnique(data.examinations(), Examination::code, "examinations.csv", problems);
        checkUnique(data.examSubjects(),
                item -> new ExamSubjectIdentity(item.examCode(), item.subjectCode()),
                "exam_subjects.csv", problems);
        checkUnique(data.marks(), MarkRecord::key, "marks.csv", problems);
        validateReferences(data.students(), data.subjects(), data.examinations(),
                data.examSubjects(), data.marks(), problems);
        if (!problems.isEmpty()) {
            throw new DataAccessException("Refusing to save invalid data: " + String.join("; ", problems));
        }
    }

    private void validateReferences(
            List<Student> students,
            List<Subject> subjects,
            List<Examination> examinations,
            List<ExamSubject> examSubjects,
            List<MarkRecord> marks,
            List<String> problems) {
        Set<String> studentCodes = new HashSet<>();
        students.forEach(student -> studentCodes.add(student.rollNumber()));
        Set<String> subjectCodes = new HashSet<>();
        subjects.forEach(subject -> subjectCodes.add(subject.code()));
        Set<String> examCodes = new HashSet<>();
        examinations.forEach(examination -> examCodes.add(examination.code()));
        Map<ExamSubjectIdentity, ExamSubject> maxima = new HashMap<>();
        for (ExamSubject examSubject : examSubjects) {
            if (!examCodes.contains(examSubject.examCode())) {
                problems.add("exam_subjects.csv: unknown examination " + examSubject.examCode());
            }
            if (!subjectCodes.contains(examSubject.subjectCode())) {
                problems.add("exam_subjects.csv: unknown subject " + examSubject.subjectCode());
            }
            maxima.put(new ExamSubjectIdentity(examSubject.examCode(), examSubject.subjectCode()), examSubject);
        }
        for (MarkRecord record : marks) {
            MarkKey key = record.key();
            if (!studentCodes.contains(key.rollNumber())) {
                problems.add("marks.csv: unknown student " + key.rollNumber());
            }
            ExamSubject examSubject = maxima.get(new ExamSubjectIdentity(key.examCode(), key.subjectCode()));
            if (examSubject == null) {
                problems.add("marks.csv: unknown examination subject " + key.examCode()
                        + "/" + key.subjectCode());
            } else if (record.mark().status() == MarkStatus.SCORED) {
                try {
                    markValidator.validate(record.mark(), examSubject.maximumMarks());
                } catch (RuntimeException exception) {
                    problems.add("marks.csv: " + safeMessage(exception));
                }
            }
        }
    }

    private <T> void checkUnique(
            List<T> items, Function<T, ?> keyFunction, String file, List<String> problems) {
        Set<Object> keys = new HashSet<>();
        for (T item : items) {
                Object key = keyFunction.apply(item);
            if (!keys.add(key)) {
                problems.add(file + ": duplicate identifier " + key);
            }
        }
    }

    private List<String> markFields(MarkRecord record) {
        Mark mark = record.mark();
        return List.of(record.key().rollNumber(), record.key().examCode(), record.key().subjectCode(),
                mark.status().name(), mark.score() == null ? "" : mark.score().toPlainString());
    }

    private List<String> historyFields(MarkHistoryEntry entry) {
        return List.of(
                entry.changedAt().toString(),
                entry.key().rollNumber(),
                entry.key().examCode(),
                entry.key().subjectCode(),
                entry.oldMark() == null ? "" : entry.oldMark().status().name(),
                entry.oldMark() == null || entry.oldMark().score() == null
                        ? "" : entry.oldMark().score().toPlainString(),
                entry.newMark().status().name(),
                entry.newMark().score() == null ? "" : entry.newMark().score().toPlainString(),
                entry.source().name());
    }

    private void writeTable(String fileName, List<String> header, List<List<String>> rows) throws IOException {
        Path target = dataDirectory.resolve(fileName);
        Path temporary = dataDirectory.resolve(fileName + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            writer.write(CsvCodec.encodeRecord(header));
            writer.newLine();
            for (List<String> row : rows) {
                writer.write(CsvCodec.encodeRecord(row));
                writer.newLine();
            }
        }
        moveReplacing(temporary, target);
    }

    private void createBackup() throws IOException {
        Files.createDirectories(backupDirectory);
        Path archive = backupDirectory.resolve("smartgrade-backup-" + Instant.now().toEpochMilli()
                + "-" + UUID.randomUUID() + ".zip");
        try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(
                archive, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE));
             var files = Files.walk(dataDirectory)) {
            for (Path file : files.filter(Files::isRegularFile)
                    .filter(path -> !path.getFileName().toString().equals(SAVE_MARKER))
                    .toList()) {
                String relative = dataDirectory.relativize(file).toString().replace('\\', '/');
                output.putNextEntry(new ZipEntry(relative));
                Files.copy(file, output);
                output.closeEntry();
            }
        } catch (IOException exception) {
            Files.deleteIfExists(archive);
            throw exception;
        }
        List<Path> available = backups();
        for (int index = BACKUP_LIMIT; index < available.size(); index++) {
            Files.deleteIfExists(available.get(index));
        }
    }

    private boolean containsAnyFiles(Path folder) throws IOException {
        try (var entries = Files.list(folder)) {
            return entries.findAny().isPresent();
        }
    }

    private void replaceFile(Path source, Path target) throws IOException {
        Path temporary = target.resolveSibling(target.getFileName() + ".restore.tmp");
        Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
        moveReplacing(temporary, target);
    }

    private void moveReplacing(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void deleteTree(Path folder) {
        try (var paths = Files.walk(folder)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        } catch (IOException exception) {
            throw new DataAccessException("Could not remove temporary recovery files.", exception);
        }
    }

    private long lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException exception) {
            throw new DataAccessException("Could not inspect a backup file.", exception);
        }
    }

    private record ExamSubjectIdentity(String examCode, String subjectCode) {
    }

    private record SettingRow(String category, String key, String value) {
    }

    private String cell(List<String> row, int index) {
        return row.get(index);
    }

    private java.math.BigDecimal decimal(List<String> row, int index) {
        return parseDecimal(cell(row, index));
    }

    private java.math.BigDecimal parseDecimal(String value) {
        try {
            return new java.math.BigDecimal(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("invalid decimal value '" + value + "'", exception);
        }
    }

    private String safeMessage(Throwable exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? exception.getClass().getSimpleName() : message;
    }

    @FunctionalInterface
    private interface RowParser<T> {
        T parse(List<String> row);
    }
}
