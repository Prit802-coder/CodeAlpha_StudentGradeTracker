package com.codealpha.smartgrade.ui;

/**
 * Allows a screen to protect edits that have not yet been saved.
 */
public interface NavigationGuard {
    /**
     * Confirms whether the user allows pending edits to be discarded.
     *
     * @return true when navigation may proceed
     */
    boolean canLeave();
}
