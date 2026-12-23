package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.ExamTrend;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Student;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Produces date-ordered raw and class-relative student performance changes.
 */
public final class TrendService {
    private final ResultQueryService resultQueryService;

    /**
     * Creates a trend service using the shared result query layer.
     *
     * @param resultQueryService examination result calculations
     */
    public TrendService(ResultQueryService resultQueryService) {
        this.resultQueryService = Objects.requireNonNull(resultQueryService, "resultQueryService");
    }

    /**
     * Builds trends for one student in exam-date order.
     *
     * @param data academic snapshot
     * @param student student to track
     * @return one trend point per configured examination
     */
    public List<ExamTrend> forStudent(AcademicData data, Student student) {
        List<Examination> examinations = data.examinations().stream()
                .sorted(Comparator.comparing(Examination::date).thenComparing(Examination::code))
                .toList();
        List<ExamResult> studentResults = new ArrayList<>();
        List<Optional<BigDecimal>> classAverages = new ArrayList<>();
        for (Examination examination : examinations) {
            List<ExamResult> classResults = resultQueryService.resultsFor(data, examination);
            studentResults.add(classResults.stream()
                    .filter(result -> result.student().rollNumber().equals(student.rollNumber()))
                    .findFirst().orElse(null));
            classAverages.add(resultQueryService.classAverage(classResults));
        }

        List<ExamTrend> trends = new ArrayList<>();
        ExamResult previous = null;
        int previousIndex = -1;
        for (int index = 0; index < examinations.size(); index++) {
            ExamResult current = studentResults.get(index);
            Optional<BigDecimal> percentage = current == null
                    ? Optional.empty() : current.percentage();
            Optional<BigDecimal> rawChange = Optional.empty();
            Optional<BigDecimal> relativeChange = Optional.empty();
            if (current != null && current.percentage().isPresent()
                    && previous != null && previous.percentage().isPresent()) {
                BigDecimal studentChange = current.percentage().orElseThrow()
                        .subtract(previous.percentage().orElseThrow());
                rawChange = Optional.of(studentChange.setScale(2, RoundingMode.HALF_UP));
                Optional<BigDecimal> currentClass = classAverages.get(index);
                Optional<BigDecimal> previousClass = classAverages.get(previousIndex);
                if (current.allMarksScored() && previous.allMarksScored()
                        && currentClass.isPresent() && previousClass.isPresent()) {
                    BigDecimal classChange = currentClass.orElseThrow().subtract(previousClass.orElseThrow());
                    relativeChange = Optional.of(studentChange.subtract(classChange)
                            .setScale(2, RoundingMode.HALF_UP));
                }
            }
            trends.add(new ExamTrend(examinations.get(index), percentage, rawChange, relativeChange));
            if (current != null && current.percentage().isPresent()) {
                previous = current;
                previousIndex = index;
            }
        }
        return List.copyOf(trends);
    }
}
