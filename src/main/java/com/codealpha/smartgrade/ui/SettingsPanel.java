package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.*;
import com.codealpha.smartgrade.repository.CsvDataRepository;
import com.codealpha.smartgrade.service.AcademicService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

public class SettingsPanel extends JPanel implements RefreshablePanel {

    private final AcademicService academicService;
    private final CsvDataRepository repository;
    private final Runnable afterChange;

    private final DefaultTableModel gradeModel =
            new DefaultTableModel(new Object[]{"Grade", "Minimum Percentage"}, 0);

    private final JTable gradeTable = new JTable(gradeModel);

    private final JTextField subjectPassField = new JTextField(8);
    private final JTextField overallPassField = new JTextField(8);
    private final JCheckBox everySubjectCheck =
            new JCheckBox("Every subject must be passed");

    private final JCheckBox absenceCheck =
            new JCheckBox("Treat absence as zero and fail");

    private final JTextField nearPassField = new JTextField(8);
    private final JTextField dropField = new JTextField(8);
    private final JTextField weakThresholdField = new JTextField(8);
    private final JTextField weakCountField = new JTextField(8);
    private final JTextField weakWindowField = new JTextField(8);

    private final DefaultListModel<String> backupModel =
            new DefaultListModel<>();

    private final JList<String> backupList = new JList<>(backupModel);

    public SettingsPanel(
            AcademicService academicService,
            CsvDataRepository repository,
            Runnable afterChange) {

        this.academicService = academicService;
        this.repository = repository;
        this.afterChange = afterChange;

        setLayout(new BorderLayout(15, 15));
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel heading = new JLabel("Settings");
        heading.setFont(SmartGradeTheme.HEADING_FONT);
        heading.setForeground(SmartGradeTheme.TEXT);

        add(heading, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Grading Scale", createGradingPanel());
        tabs.addTab("Passing Rules", createPassingPanel());
        tabs.addTab("Absence & Warnings", createWarningPanel());
        tabs.addTab("Backups", createBackupPanel());

        add(tabs, BorderLayout.CENTER);

        loadSettings();
        loadBackups();
    }

    private JPanel createGradingPanel() {

        JPanel panel = createSectionPanel();

        JLabel description = new JLabel(
                "Configure the minimum percentage required for each grade.");

        panel.add(description, BorderLayout.NORTH);

        gradeTable.setRowHeight(30);
        SmartGradeTheme.styleTable(gradeTable);

        panel.add(new JScrollPane(gradeTable), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton addButton = new JButton("Add Grade");
        JButton removeButton = new JButton("Remove Selected");
        JButton saveButton = new JButton("Save Grading Scale");

        SmartGradeTheme.primaryButton(saveButton);

        addButton.addActionListener(e -> {
            gradeModel.addRow(new Object[]{"", ""});
        });

        removeButton.addActionListener(e -> {
            int row = gradeTable.getSelectedRow();

            if (row >= 0) {
                gradeModel.removeRow(row);
            } else {
                JOptionPane.showMessageDialog(this,
                        "Select a grade to remove.");
            }
        });

        saveButton.addActionListener(e -> saveSettings());

        buttons.add(addButton);
        buttons.add(removeButton);
        buttons.add(saveButton);

        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createPassingPanel() {

        JPanel panel = createSectionPanel();
        panel.setLayout(new GridBagLayout());

        GridBagConstraints c = createConstraints();

        addFormRow(panel, c, 0, "Subject pass percentage:",
                subjectPassField);

        addFormRow(panel, c, 1, "Overall pass percentage:",
                overallPassField);

        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        panel.add(everySubjectCheck, c);

        JButton saveButton = new JButton("Save Passing Rules");
        SmartGradeTheme.primaryButton(saveButton);
        saveButton.addActionListener(e -> saveSettings());

        c.gridy = 3;
        panel.add(saveButton, c);

        return panel;
    }

    private JPanel createWarningPanel() {

        JPanel panel = createSectionPanel();
        panel.setLayout(new GridBagLayout());

        GridBagConstraints c = createConstraints();

        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        panel.add(absenceCheck, c);

        addFormRow(panel, c, 1, "Near-pass warning range (%):",
                nearPassField);

        addFormRow(panel, c, 2, "Relative performance drop (%):",
                dropField);

        addFormRow(panel, c, 3, "Weak subject threshold (%):",
                weakThresholdField);

        addFormRow(panel, c, 4, "Required weak exams:",
                weakCountField);

        addFormRow(panel, c, 5, "Recent exam window:",
                weakWindowField);

        JButton saveButton = new JButton("Save Settings");
        SmartGradeTheme.primaryButton(saveButton);
        saveButton.addActionListener(e -> saveSettings());

        c.gridx = 0;
        c.gridy = 6;
        c.gridwidth = 2;

        panel.add(saveButton, c);

        return panel;
    }

    private JPanel createBackupPanel() {

        JPanel panel = createSectionPanel();

        JLabel description = new JLabel(
                "Available automatic backups (newest first):");

        panel.add(description, BorderLayout.NORTH);

        panel.add(new JScrollPane(backupList), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton refreshButton = new JButton("Refresh");
        JButton restoreButton = new JButton("Restore Latest Backup");

        SmartGradeTheme.primaryButton(restoreButton);

        refreshButton.addActionListener(e -> loadBackups());

        restoreButton.addActionListener(e -> restoreBackup());

        buttons.add(refreshButton);
        buttons.add(restoreButton);

        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createSectionPanel() {

        JPanel panel = new JPanel(new BorderLayout(15, 15));

        panel.setBackground(SmartGradeTheme.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        return panel;
    }

    private GridBagConstraints createConstraints() {

        GridBagConstraints c = new GridBagConstraints();

        c.insets = new Insets(10, 10, 10, 10);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        return c;
    }

    private void addFormRow(
            JPanel panel,
            GridBagConstraints c,
            int row,
            String label,
            JTextField field) {

        c.gridwidth = 1;
        c.gridy = row;

        c.gridx = 0;
        panel.add(new JLabel(label), c);

        c.gridx = 1;
        panel.add(field, c);
    }

    private void loadSettings() {

        ApplicationSettings settings =
                academicService.snapshot().settings();

        gradeModel.setRowCount(0);

        for (GradeBand band : settings.gradingScale().bands()) {
            gradeModel.addRow(new Object[]{
                    band.grade(),
                    band.minimumPercent().toPlainString()
            });
        }

        PassingRules rules = settings.passingRules();

        subjectPassField.setText(
                rules.subjectPassPercent().toPlainString());

        overallPassField.setText(
                rules.overallPassPercent().toPlainString());

        everySubjectCheck.setSelected(
                rules.everySubjectMustPass());

        absenceCheck.setSelected(
                settings.absenceCountsAsFail());

        nearPassField.setText(
                settings.nearPassWindowPercent().toPlainString());

        dropField.setText(
                settings.relativeDropThresholdPercent().toPlainString());

        weakThresholdField.setText(
                settings.weakSubjectThresholdPercent().toPlainString());

        weakCountField.setText(
                String.valueOf(settings.weakSubjectExamCount()));

        weakWindowField.setText(
                String.valueOf(settings.weakSubjectWindow()));
    }

    private void saveSettings() {

        try {

            List<GradeBand> bands = new java.util.ArrayList<>();

            for (int i = 0; i < gradeModel.getRowCount(); i++) {

                String grade = String.valueOf(
                        gradeModel.getValueAt(i, 0)).trim();

                String percentage = String.valueOf(
                        gradeModel.getValueAt(i, 1)).trim();

                bands.add(new GradeBand(
                        grade,
                        new BigDecimal(percentage)));
            }

            GradingScale scale = new GradingScale(bands);

            PassingRules passingRules = new PassingRules(
                    new BigDecimal(subjectPassField.getText().trim()),
                    new BigDecimal(overallPassField.getText().trim()),
                    everySubjectCheck.isSelected()
            );

            ApplicationSettings settings = new ApplicationSettings(
                    scale,
                    passingRules,
                    absenceCheck.isSelected(),
                    new BigDecimal(nearPassField.getText().trim()),
                    new BigDecimal(dropField.getText().trim()),
                    new BigDecimal(weakThresholdField.getText().trim()),
                    Integer.parseInt(weakCountField.getText().trim()),
                    Integer.parseInt(weakWindowField.getText().trim())
            );

            academicService.updateSettings(settings);

            JOptionPane.showMessageDialog(this,
                    "Settings saved successfully!",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);

            afterChange.run();

        } catch (NumberFormatException exception) {

            JOptionPane.showMessageDialog(this,
                    "Please enter valid numeric values.",
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE);

        } catch (IllegalArgumentException exception) {

            JOptionPane.showMessageDialog(this,
                    exception.getMessage(),
                    "Validation Error",
                    JOptionPane.ERROR_MESSAGE);

        } catch (Exception exception) {

            JOptionPane.showMessageDialog(this,
                    "Could not save settings: " + exception.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadBackups() {

        backupModel.clear();

        try {

            List<Path> backups = repository.backups();

            for (Path backup : backups) {
                backupModel.addElement(backup.getFileName().toString());
            }

            if (backups.isEmpty()) {
                backupModel.addElement("No backups available yet.");
            }

        } catch (Exception exception) {

            JOptionPane.showMessageDialog(this,
                    "Could not load backups: " + exception.getMessage(),
                    "Backup Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void restoreBackup() {

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Restore the latest backup?\n\n"
                        + "This will replace the current saved academic data.\n"
                        + "You should restart SmartGrade after restoration.",
                "Confirm Backup Restoration",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            repository.restoreLatestBackup();

            JOptionPane.showMessageDialog(this,
                    "Latest backup restored successfully.\n"
                            + "Please restart SmartGrade to reload the restored data.",
                    "Backup Restored",
                    JOptionPane.INFORMATION_MESSAGE);

            loadBackups();

        } catch (Exception exception) {

            JOptionPane.showMessageDialog(this,
                    "Could not restore backup: " + exception.getMessage(),
                    "Restore Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void refresh() {
        loadSettings();
        loadBackups();
    }
}