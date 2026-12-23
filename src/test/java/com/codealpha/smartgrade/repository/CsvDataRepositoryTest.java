package com.codealpha.smartgrade.repository;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkChangeSource;
import com.codealpha.smartgrade.domain.MarkHistoryEntry;
import com.codealpha.smartgrade.domain.MarkKey;
import com.codealpha.smartgrade.domain.MarkRecord;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.domain.Subject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvDataRepositoryTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void savesAndLoadsQuotedUtf8RecordsAndMarkStates() {
        CsvDataRepository repository = new CsvDataRepository(temporaryDirectory.resolve("data"));
        AcademicData expected = sampleData();

        repository.save(expected);

        assertEquals(expected, repository.load());
        assertFalse(repository.hasInterruptedSave());
    }

    @Test
    void corruptRowsAreReportedWithFileAndLineWithoutChangingFiles() throws Exception {
        Path dataDirectory = temporaryDirectory.resolve("data");
        CsvDataRepository repository = new CsvDataRepository(dataDirectory);
        repository.save(sampleData());
        Path marks = dataDirectory.resolve("marks.csv");
        String original = Files.readString(marks, StandardCharsets.UTF_8);
        Files.writeString(marks, original.replace("SCORED,0.00", "SCORED,not-a-number"), StandardCharsets.UTF_8);
        String corrupt = Files.readString(marks, StandardCharsets.UTF_8);

        DataLoadException exception = assertThrows(DataLoadException.class, repository::load);

        assertTrue(exception.problems().stream().anyMatch(problem -> problem.contains("marks.csv:2")));
        assertEquals(corrupt, Files.readString(marks, StandardCharsets.UTF_8));
    }

    @Test
    void interruptedSaveCanRestoreTheMostRecentCompleteBackup() throws Exception {
        Path dataDirectory = temporaryDirectory.resolve("data");
        CsvDataRepository repository = new CsvDataRepository(dataDirectory);
        repository.save(sampleData());
        AcademicData updated = withStudentName(sampleData(), "Saved version");
        repository.save(updated);
        AcademicData current = withStudentName(sampleData(), "Current version");
        repository.save(current);

        assertEquals(2, repository.backups().size());
        assertEquals("Current version", repository.load().students().get(0).name());

        Files.writeString(dataDirectory.resolve(".save-in-progress"), "interrupted");
        assertThrows(InterruptedSaveException.class, repository::load);

        repository.restoreLatestBackup();

        assertFalse(repository.hasInterruptedSave());
        assertEquals("Saved version", repository.load().students().get(0).name());
    }

    @Test
    void retainsOnlyTheLatestFiveBackups() {
        CsvDataRepository repository = new CsvDataRepository(temporaryDirectory.resolve("data"));
        for (int version = 0; version < 8; version++) {
            repository.save(withStudentName(sampleData(), "Version " + version));
        }

        assertEquals(5, repository.backups().size());
    }

    private AcademicData withStudentName(AcademicData data, String name) {
        List<Student> students = data.students().stream()
                .map(student -> student.rollNumber().equals("R,1")
                        ? new Student(student.rollNumber(), name) : student)
                .toList();
        return new AcademicData(students, data.subjects(), data.examinations(), data.examSubjects(),
                data.marks(), data.markHistory());
    }

    private AcademicData sampleData() {
        MarkKey scoredKey = new MarkKey("R,1", "EX1", "SUB1");
        MarkKey absentKey = new MarkKey("R2", "EX1", "SUB1");
        MarkKey missingKey = new MarkKey("R3", "EX1", "SUB1");
        return new AcademicData(
                List.of(new Student("R,1", "Ada \"Ace\" Lovelace"),
                        new Student("R2", "Grace Hopper"),
                        new Student("R3", "Katherine Johnson")),
                List.of(new Subject("SUB1", "Mathematics, Advanced")),
                List.of(new Examination("EX1", "Final", LocalDate.of(2026, 12, 1),
                        BigDecimal.valueOf(100))),
                List.of(new ExamSubject("EX1", "SUB1", new BigDecimal("100.00"))),
                List.of(new MarkRecord(scoredKey, Mark.scored(new BigDecimal("0.00"))),
                        new MarkRecord(absentKey, Mark.absent()),
                        new MarkRecord(missingKey, Mark.notEntered())),
                List.of(new MarkHistoryEntry(Instant.parse("2026-12-01T10:00:00Z"),
                        scoredKey, Mark.absent(), Mark.scored(new BigDecimal("0.00")),
                        MarkChangeSource.MANUAL)));
    }
}
