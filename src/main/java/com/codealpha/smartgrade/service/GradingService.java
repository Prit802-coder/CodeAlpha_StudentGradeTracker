package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.GradeBand;
import com.codealpha.smartgrade.domain.GradingScale;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.domain.PassingRules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Applies grading boundaries and passing rules to calculated percentages.
 */
public final class GradingService {
    private static final int DISPLAY_PERCENT_SCALE = 2;
    private final GradingScale gradingScale;
    private final PassingRules passingRules;

    /**
     * Creates a grading service with explicit grading and passing configuration.
     *
     * @param gradingScale configured grade bands
     * @param passingRules configured pass thresholds
     */
    public GradingService(GradingScale gradingScale, PassingRules passingRules) {
        this.gradingScale = Objects.requireNonNull(gradingScale, "gradingScale");
        this.passingRules = Objects.requireNonNull(passingRules, "passingRules");
    }

    /**
     * Rounds a calculated percentage using the application's display rule.
     *
     * @param percentage unrounded percentage
     * @return percentage rounded to two decimal places using HALF_UP
     */
    public BigDecimal roundedPercentage(BigDecimal percentage) {
        Objects.requireNonNull(percentage, "percentage");
        return percentage.setScale(DISPLAY_PERCENT_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Finds the grade after applying the two-decimal percentage rounding rule.
     *
     * @param percentage calculated percentage
     * @return matching grade band
     */
    public GradeBand gradeFor(BigDecimal percentage) {
        BigDecimal rounded = roundedPercentage(percentage);
        return gradingScale.bands().stream()
                .filter(band -> rounded.compareTo(band.minimumPercent()) >= 0)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The grading scale must cover every percentage."));
    }

    /**
     * Applies completeness and absence rules before returning a grade.
     *
     * @param percentage calculated percentage, when available
     * @param complete whether every required mark has been entered
     * @param hasAbsence whether at least one mark is absent
     * @param absenceCountsAsFail configured absence policy
     * @return empty when the result is incomplete, otherwise its grade
     */
    public Optional<GradeBand> gradeForResult(
            BigDecimal percentage,
            boolean complete,
            boolean hasAbsence,
            boolean absenceCountsAsFail) {
        return gradeForResult(percentage, complete, hasAbsence, absenceCountsAsFail, true);
    }

    /**
     * Applies completeness, absence, overall and subject pass rules before grading.
     *
     * @param percentage calculated percentage, when available
     * @param complete whether every required mark has been entered
     * @param hasAbsence whether at least one mark is absent
     * @param absenceCountsAsFail configured absence policy
     * @param everySubjectPassed whether each individual subject passed
     * @return empty when the result is incomplete, otherwise its grade
     */
    public Optional<GradeBand> gradeForResult(
            BigDecimal percentage,
            boolean complete,
            boolean hasAbsence,
            boolean absenceCountsAsFail,
            boolean everySubjectPassed) {
        if (!complete || (hasAbsence && !absenceCountsAsFail)) {
            return Optional.empty();
        }
        BigDecimal rounded = roundedPercentage(Objects.requireNonNull(percentage, "percentage"));
        boolean overallPassed = rounded.compareTo(passingRules.overallPassPercent()) >= 0;
        boolean subjectRuleFailed = passingRules.everySubjectMustPass() && !everySubjectPassed;
        if (hasAbsence || !overallPassed || subjectRuleFailed) {
            return Optional.of(lowestGrade());
        }
        return Optional.of(gradeFor(rounded));
    }

    /**
     * Determines whether an overall percentage and subject outcomes pass.
     *
     * @param overallPercent calculated overall percentage
     * @param everySubjectPassed whether each individual subject passed
     * @param marks all marks included in the result
     * @param absenceCountsAsFail configured absence policy
     * @return true if the result passes
     */
    public boolean passes(
            BigDecimal overallPercent,
            boolean everySubjectPassed,
            Iterable<Mark> marks,
            boolean absenceCountsAsFail) {
        Objects.requireNonNull(overallPercent, "overallPercent");
        Objects.requireNonNull(marks, "marks");
        boolean hasAbsence = false;
        for (Mark mark : marks) {
            Objects.requireNonNull(mark, "mark");
            if (mark.status() == MarkStatus.NOT_ENTERED) {
                return false;
            }
            hasAbsence |= mark.status() == MarkStatus.ABSENT;
        }
        if (hasAbsence && !absenceCountsAsFail) {
            return false;
        }
        boolean overallPass = roundedPercentage(overallPercent)
                .compareTo(passingRules.overallPassPercent()) >= 0;
        return overallPass && (!passingRules.everySubjectMustPass() || everySubjectPassed) && !hasAbsence;
    }

    /**
     * Determines whether one subject percentage passes the configured threshold.
     *
     * @param percentage subject percentage
     * @return true if the subject passes
     */
    public boolean subjectPasses(BigDecimal percentage) {
        return roundedPercentage(percentage).compareTo(passingRules.subjectPassPercent()) >= 0;
    }

    private GradeBand lowestGrade() {
        return gradingScale.bands().get(gradingScale.bands().size() - 1);
    }
}
