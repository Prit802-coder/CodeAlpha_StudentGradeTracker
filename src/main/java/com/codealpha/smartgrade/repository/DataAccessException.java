package com.codealpha.smartgrade.repository;

/**
 * Base exception for failures that prevent safe data loading or saving.
 */
public class DataAccessException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates an explanatory persistence exception.
     *
     * @param message details suitable for the user
     */
    public DataAccessException(String message) {
        super(message);
    }

    /**
     * Creates an explanatory persistence exception with its cause.
     *
     * @param message details suitable for the user
     * @param cause underlying I/O or parsing failure
     */
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
