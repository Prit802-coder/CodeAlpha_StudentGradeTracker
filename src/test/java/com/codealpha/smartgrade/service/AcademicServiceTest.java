package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkChangeSource;
import com.codealpha.smartgrade.domain.MarkKey;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.domain.Subject;
import com.codealpha.smartgrade.repository.CsvDataRepository;
import com.codealpha.smartgrade.repository.DataAccessException;
import com.codealpha.smartgrade.repository.DataRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcademicServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void warnsAboutNormalizedDuplicateNamesButDoesNotBlockAdding() {
        AcademicService service = service();
        service.addStudent(new Student("R1", "  Ada   Lovelace "));

        assertEquals(1, service.possibleDuplicateNames("ada lovelace", null).size());
        service.addStudent(new Student("R2", "ADA LOVELACE"));
        assertEquals(2, service.searchStudents("ada").size());
        assertThrows(IllegalArgumentException.class, () -> service.addStudent(new Student("R1", "Another")));
    }

    @Test
    void persistsMarkChangesAndHistoryAndKeepsZeroDistinctFromAbsence() {
        AcademicService service = serviceWithAssessment();
        MarkKey key = new MarkKey("R1", "EX1", "MATH");

        assertTrue(service.setMark(key, Mark.scored(new BigDecimal("0.00")), MarkChangeSource.MANUAL));
        assertFalse(service.setMark(key, Mark.scored(BigDecimal.ZERO), MarkChangeSource.MANUAL));
        assertEquals(MarkStatus.SCORED, service.markFor(key).status());
        assertEquals(1, service.snapshot().markHistory().size());
        assertEquals(MarkStatus.NOT_ENTERED,
                service.snapshot().markHistory().get(0).oldMark().status());

        service.setMark(key, Mark.absent(), MarkChangeSource.IMPORT);

        assertEquals(MarkStatus.ABSENT, service.markFor(key).status());
        assertEquals(2, service.snapshot().markHistory().size());
        assertEquals(MarkChangeSource.IMPORT, service.snapshot().markHistory().get(1).source());
        assertEquals(service.snapshot(), new CsvDataRepository(temporaryDirectory.resolve("data")).load());
    }

    @Test
    void refusesToLowerMaximumAndRetainsHistoryWhenRecordsAreDeleted() {
        AcademicService service = serviceWithAssessment();
        MarkKey key = new MarkKey("R1", "EX1", "MATH");
        service.setMark(key, Mark.scored(BigDecimal.valueOf(50)), MarkChangeSource.MANUAL);

        assertThrows(IllegalArgumentException.class,
                () -> service.setExamSubject(new ExamSubject("EX1", "MATH", BigDecimal.valueOf(49))));
        assertEquals(1, service.deleteStudent("R1"));
        assertTrue(service.snapshot().students().isEmpty());
        assertTrue(service.snapshot().marks().isEmpty());
        assertEquals(1, service.snapshot().markHistory().size());
    }

    @Test
    void doesNotPublishAChangeWhenPersistenceFails() {
        DataRepository repository = new DataRepository() {
            private AcademicData stored = AcademicData.empty();

            @Override
            public AcademicData load() {
                return stored;
            }

            @Override
            public void save(AcademicData data) {
                throw new DataAccessException("simulated disk failure");
            }
        };
        AcademicService service = new AcademicService(repository);

        assertThrows(DataAccessException.class, () -> service.addStudent(new Student("R1", "Ada")));
        assertTrue(service.snapshot().students().isEmpty());
    }

    private AcademicService service() {
        return new AcademicService(new CsvDataRepository(temporaryDirectory.resolve("data")));
    }

    private AcademicService serviceWithAssessment() {
        AcademicService service = service();
        service.addStudent(new Student("R1", "Ada Lovelace"));
        service.addSubject(new Subject("MATH", "Mathematics"));
        service.addExamination(new Examination("EX1", "Final", LocalDate.of(2026, 12, 1),
                BigDecimal.valueOf(100)));
        service.setExamSubject(new ExamSubject("EX1", "MATH", BigDecimal.valueOf(100)));
        return service;
    }
}
