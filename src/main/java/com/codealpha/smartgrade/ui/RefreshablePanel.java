package com.codealpha.smartgrade.ui;

/**
 * Marks a screen that can refresh its displayed values from current services.
 */
public interface RefreshablePanel {
    /**
     * Rebuilds the visible screen from current application data.
     */
    void refresh();
}
