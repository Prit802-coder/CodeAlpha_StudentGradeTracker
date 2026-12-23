package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.StudentWarning;
import com.codealpha.smartgrade.domain.WarningFlag;
import com.codealpha.smartgrade.domain.WarningStatus;
import com.codealpha.smartgrade.service.AcademicService;
import com.codealpha.smartgrade.service.WarningService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Displays explainable academic warnings for students.
 */
public final class EarlyWarningsPanel extends JPanel implements RefreshablePanel {

    private final AcademicService academicService;
    private final WarningService warningService;

    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> statusFilter =
            new JComboBox<>(new String[]{"All Students", "HIGH", "WATCH", "CLEAR", "NOT ASSESSED"});

    private final JLabel highCount = new JLabel("0");
    private final JLabel watchCount = new JLabel("0");
    private final JLabel clearCount = new JLabel("0");
    private final JLabel unassessedCount = new JLabel("0");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Priority", "Roll Number", "Student Name", "Warning Count", "Warning Reasons"},
            0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable warningTable = new JTable(tableModel);

    private List<StudentWarning> allWarnings = new ArrayList<>();

    public EarlyWarningsPanel(AcademicService academicService, WarningService warningService) {
        this.academicService = academicService;
        this.warningService = warningService;

        setLayout(new BorderLayout(0, 18));
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        add(createHeader(), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);

        configureTable();
        configureListeners();
        refresh();
    }

    private JPanel createHeader() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JPanel heading = new JPanel();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.setOpaque(false);

        JLabel title = new JLabel("Early Warning System");
        title.setFont(SmartGradeTheme.HEADING_FONT);
        title.setForeground(SmartGradeTheme.TEXT);

        JLabel subtitle = new JLabel(
                "Identify students who may need academic support before performance declines.");
        subtitle.setFont(SmartGradeTheme.BODY_FONT);
        subtitle.setForeground(SmartGradeTheme.SECONDARY_TEXT);

        heading.add(title);
        heading.add(Box.createVerticalStrut(6));
        heading.add(subtitle);

        panel.add(heading, BorderLayout.WEST);
        return panel;
    }

    private JPanel createMainContent() {
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);

        JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);

        cards.add(createMetricCard("HIGH PRIORITY", highCount, new Color(254, 226, 226),
                SmartGradeTheme.DANGER));
        cards.add(createMetricCard("NEEDS ATTENTION", watchCount, new Color(254, 243, 199),
                SmartGradeTheme.WARNING));
        cards.add(createMetricCard("CLEAR", clearCount, new Color(220, 252, 231),
                SmartGradeTheme.SUCCESS));
        cards.add(createMetricCard("NOT ASSESSED", unassessedCount, SmartGradeTheme.LIGHT_BLUE,
                SmartGradeTheme.PRIMARY));

        top.add(cards, BorderLayout.NORTH);

        JPanel filters = new JPanel(new BorderLayout(12, 0));
        filters.setOpaque(false);

        JLabel searchLabel = new JLabel("Search:");
        searchLabel.setFont(SmartGradeTheme.BODY_FONT);
        searchLabel.setForeground(SmartGradeTheme.TEXT);

        JPanel searchPanel = new JPanel(new BorderLayout(8, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(searchLabel, BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);

        searchField.setFont(SmartGradeTheme.BODY_FONT);
        searchField.setToolTipText("Search by student name or roll number");

        statusFilter.setFont(SmartGradeTheme.BODY_FONT);
        statusFilter.setPreferredSize(new Dimension(170, 36));

        filters.add(searchPanel, BorderLayout.CENTER);
        filters.add(statusFilter, BorderLayout.EAST);

        top.add(filters, BorderLayout.SOUTH);

        content.add(top, BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(SmartGradeTheme.WHITE);
        tableCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SmartGradeTheme.BORDER),
                new EmptyBorder(16, 16, 16, 16)));

        JLabel tableTitle = new JLabel("Student Warning Assessments");
        tableTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        tableTitle.setForeground(SmartGradeTheme.TEXT);
        tableTitle.setBorder(new EmptyBorder(0, 0, 14, 0));

        warningTable.setFillsViewportHeight(true);
        JScrollPane scrollPane = new JScrollPane(warningTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(SmartGradeTheme.BORDER));

        tableCard.add(tableTitle, BorderLayout.NORTH);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        content.add(tableCard, BorderLayout.CENTER);

        return content;
    }

    private JPanel createMetricCard(String title, JLabel value, Color background, Color foreground) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(SmartGradeTheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SmartGradeTheme.BORDER),
                new EmptyBorder(15, 16, 15, 16)));

        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 11));
        heading.setForeground(SmartGradeTheme.SECONDARY_TEXT);

        value.setFont(new Font("Segoe UI", Font.BOLD, 28));
        value.setForeground(foreground);

        card.add(heading);
        card.add(Box.createVerticalStrut(10));
        card.add(value);

        return card;
    }

    private void configureTable() {
        warningTable.setRowHeight(48);
        warningTable.setFont(SmartGradeTheme.BODY_FONT);
        warningTable.setForeground(SmartGradeTheme.TEXT);
        warningTable.setBackground(SmartGradeTheme.WHITE);
        warningTable.setSelectionBackground(SmartGradeTheme.LIGHT_BLUE);
        warningTable.setSelectionForeground(SmartGradeTheme.TEXT);
        warningTable.setGridColor(SmartGradeTheme.BORDER);
        warningTable.setShowVerticalLines(false);
        warningTable.setIntercellSpacing(new Dimension(8, 4));

        warningTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        warningTable.getTableHeader().setBackground(SmartGradeTheme.LIGHT_BLUE);
        warningTable.getTableHeader().setForeground(SmartGradeTheme.TEXT);
        warningTable.getTableHeader().setPreferredSize(new Dimension(0, 38));

        warningTable.getColumnModel().getColumn(0).setPreferredWidth(115);
        warningTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        warningTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        warningTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        warningTable.getColumnModel().getColumn(4).setPreferredWidth(420);

        warningTable.setAutoCreateRowSorter(true);

        warningTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2) {
                    showSelectedWarningDetails();
                }
            }
        });
    }

    private void configureListeners() {
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                applyFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                applyFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                applyFilters();
            }
        });

        statusFilter.addActionListener(event -> applyFilters());
    }

    @Override
    public void refresh() {
        allWarnings = warningService.assess(academicService.snapshot());
        updateMetricCards();
        applyFilters();
    }

    private void updateMetricCards() {
        long high = countByStatus(WarningStatus.HIGH);
        long watch = countByStatus(WarningStatus.WATCH);
        long clear = countByStatus(WarningStatus.CLEAR);
        long unassessed = countByStatus(WarningStatus.NOT_ASSESSED);

        highCount.setText(String.valueOf(high));
        watchCount.setText(String.valueOf(watch));
        clearCount.setText(String.valueOf(clear));
        unassessedCount.setText(String.valueOf(unassessed));
    }

    private long countByStatus(WarningStatus status) {
        return allWarnings.stream()
                .filter(warning -> warning.status() == status)
                .count();
    }

    private void applyFilters() {
        tableModel.setRowCount(0);

        String search = searchField.getText().trim().toLowerCase(Locale.ROOT);
        String selectedStatus = (String) statusFilter.getSelectedItem();

        for (StudentWarning warning : allWarnings) {
            String roll = warning.student().rollNumber();
            String name = warning.student().name();

            boolean matchesSearch = roll.toLowerCase(Locale.ROOT).contains(search)
                    || name.toLowerCase(Locale.ROOT).contains(search);

            boolean matchesStatus = selectedStatus == null
                    || selectedStatus.equals("All Students")
                    || warning.status().name().equals(selectedStatus);

            if (!matchesSearch || !matchesStatus) {
                continue;
            }

            String reasons = warning.flags().isEmpty()
                    ? (warning.status() == WarningStatus.NOT_ASSESSED
                    ? "Insufficient academic data"
                    : "No warning conditions detected")
                    : warning.flags().stream()
                    .map(WarningFlag::message)
                    .reduce((first, second) -> first + " | " + second)
                    .orElse("");

            tableModel.addRow(new Object[]{
                    warning.status().name().replace('_', ' '),
                    roll,
                    name,
                    warning.flags().size(),
                    reasons
            });
        }
    }

    private void showSelectedWarningDetails() {
        int selectedRow = warningTable.getSelectedRow();

        if (selectedRow < 0) {
            return;
        }

        int modelRow = warningTable.convertRowIndexToModel(selectedRow);
        String rollNumber = tableModel.getValueAt(modelRow, 1).toString();

        StudentWarning selected = allWarnings.stream()
                .filter(warning -> warning.student().rollNumber().equals(rollNumber))
                .findFirst()
                .orElse(null);

        if (selected == null) {
            return;
        }

        StringBuilder details = new StringBuilder();
        details.append("Student: ").append(selected.student().name()).append('\n');
        details.append("Roll Number: ").append(selected.student().rollNumber()).append('\n');
        details.append("Status: ").append(selected.status()).append("\n\n");

        if (selected.flags().isEmpty()) {
            details.append(selected.status() == WarningStatus.NOT_ASSESSED
                    ? "There is not enough scored data to assess this student."
                    : "No warning conditions were detected.");
        } else {
            details.append("Warning Reasons:\n\n");

            for (int i = 0; i < selected.flags().size(); i++) {
                details.append(i + 1).append(". ")
                        .append(selected.flags().get(i).message())
                        .append("\n\n");
            }
        }

        JTextArea textArea = new JTextArea(details.toString(), 12, 48);
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setFont(SmartGradeTheme.BODY_FONT);
        textArea.setBackground(SmartGradeTheme.WHITE);
        textArea.setBorder(new EmptyBorder(12, 12, 12, 12));

        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(textArea),
                "Student Warning Details",
                JOptionPane.INFORMATION_MESSAGE
        );
    }
}