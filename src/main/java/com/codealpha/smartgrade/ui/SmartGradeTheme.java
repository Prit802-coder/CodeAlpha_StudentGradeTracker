package com.codealpha.smartgrade.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/**
 * Shared colors and small Swing styling helpers for the SmartGrade interface.
 */
public final class SmartGradeTheme {
    public static final Color PRIMARY = new Color(0x25, 0x63, 0xEB);
    public static final Color DARK_BLUE = new Color(0x1E, 0x3A, 0x8A);
    public static final Color LIGHT_BLUE = new Color(0xEF, 0xF6, 0xFF);
    public static final Color BACKGROUND = new Color(0xF7, 0xF9, 0xFC);
    public static final Color WHITE = Color.WHITE;
    public static final Color TEXT = new Color(0x17, 0x20, 0x33);
    public static final Color SECONDARY_TEXT = new Color(0x64, 0x74, 0x8B);
    public static final Color BORDER = new Color(0xE2, 0xE8, 0xF0);
    public static final Color SUCCESS = new Color(0x16, 0xA3, 0x4A);
    public static final Color WARNING = new Color(0xD9, 0x77, 0x06);
    public static final Color DANGER = new Color(0xDC, 0x26, 0x26);
    public static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font HEADING_FONT = new Font("Segoe UI Semibold", Font.BOLD, 22);

    private SmartGradeTheme() {
    }

    /**
     * Applies application colors to common Swing controls.
     */
    public static void install() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Table.background", WHITE);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", LIGHT_BLUE);
        UIManager.put("Table.selectionForeground", DARK_BLUE);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("TableHeader.background", BACKGROUND);
        UIManager.put("TableHeader.foreground", SECONDARY_TEXT);
        UIManager.put("TextField.font", BODY_FONT);
        UIManager.put("Button.font", BODY_FONT);
        UIManager.put("Label.font", BODY_FONT);
    }

    /**
     * Styles a prominent action button.
     *
     * @param button button to style
     */
    public static void primaryButton(JButton button) {
        button.setBackground(PRIMARY);
        button.setForeground(WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
    }

    /**
     * Styles a table consistently with the application.
     *
     * @param table table to style
     */
    public static void styleTable(JTable table) {
        table.setRowHeight(36);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new java.awt.Dimension(0, 1));
        table.getTableHeader().setFont(BODY_FONT.deriveFont(Font.BOLD));
        table.getTableHeader().setReorderingAllowed(false);
    }
}
