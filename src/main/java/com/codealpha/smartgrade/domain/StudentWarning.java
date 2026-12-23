package com.codealpha.smartgrade.domain;

import java.util.List;
import java.util.Objects;

/**
 * Warning assessment for one student with every triggering reason.
 *
 * @param student assessed student
 * @param status warning severity or insufficient-data state
 * @param flags exact warning reasons
 */
public record StudentWarning(Student student, WarningStatus status, List<WarningFlag> flags) {
    /**
     * Validates and copies the assessment result.
     */
    public StudentWarning {
        Objects.requireNonNull(student, "student");
        Objects.requireNonNull(status, "status");
        flags = List.copyOf(Objects.requireNonNull(flags, "flags"));
        if (status == WarningStatus.NOT_ASSESSED && !flags.isEmpty()) {
            throw new IllegalArgumentException("An unassessed student cannot have warning flags.");
        }
    }
}
