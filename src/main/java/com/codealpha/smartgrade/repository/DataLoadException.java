package com.codealpha.smartgrade.repository;

import java.util.List;

/**
 * Reports corrupt CSV rows while preserving the original files unchanged.
 */
public final class DataLoadException extends DataAccessException {
    private static final long serialVersionUID = 1L;
    private final List<String> problems;

    /**
     * Creates a load error containing file and line details.
     *
     * @param problems corrupt file rows and causes
     */
    public DataLoadException(List<String> problems) {
        super("Data could not be loaded safely. No files were changed.");
        this.problems = List.copyOf(problems);
    }

    /**
     * Returns each corrupt row's file and line number.
     *
     * @return immutable problem descriptions
     */
    public List<String> problems() {
        return problems;
    }
}
