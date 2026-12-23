package com.codealpha.smartgrade.domain;

/**
 * Indicates that a mark is inconsistent with its status or examination maximum.
 */
public final class InvalidMarkException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates a mark validation error.
     *
     * @param message details suitable for the user
     */
    public InvalidMarkException(String message) {
        super(message);
    }
}
