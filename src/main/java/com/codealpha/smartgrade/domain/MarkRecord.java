package com.codealpha.smartgrade.domain;

import java.util.Objects;

/**
 * Associates a mark with its student, examination and subject.
 *
 * @param key unique mark key
 * @param mark mark value and state
 */
public record MarkRecord(MarkKey key, Mark mark) {
    /**
     * Ensures a record contains both its identity and mark.
     */
    public MarkRecord {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(mark, "mark");
    }
}
