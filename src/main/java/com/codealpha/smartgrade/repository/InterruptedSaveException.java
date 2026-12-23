package com.codealpha.smartgrade.repository;

/**
 * Indicates that a prior multi-file save stopped before it could finish.
 */
public final class InterruptedSaveException extends DataAccessException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates a recovery-required exception.
     */
    public InterruptedSaveException() {
        super("A previous save was interrupted. Restore a backup before loading or saving data.");
    }
}
