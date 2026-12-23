package com.codealpha.smartgrade.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * One persisted mark change, including the previous and replacement states.
 *
 * @param changedAt time the change was saved
 * @param key affected mark
 * @param oldMark previous mark, or null when the mark had never been entered
 * @param newMark saved replacement mark
 * @param source manual entry or CSV import
 */
public record MarkHistoryEntry(
        Instant changedAt,
        MarkKey key,
        Mark oldMark,
        Mark newMark,
        MarkChangeSource source) {
    /**
     * Validates the immutable audit record.
     */
    public MarkHistoryEntry {
        Objects.requireNonNull(changedAt, "changedAt");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(newMark, "newMark");
        Objects.requireNonNull(source, "source");
    }
}
