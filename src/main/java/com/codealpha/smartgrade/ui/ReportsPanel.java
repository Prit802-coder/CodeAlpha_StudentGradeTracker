package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.service.AcademicService;
import com.codealpha.smartgrade.service.ResultQueryService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Generates academic reports in HTML and CSV formats.
 */
public final class ReportsPanel extends JPanel implements RefreshablePanel {

    private final AcademicService academicService;
    private final ResultQueryService resultQueryService;

    private final JComboBox<String> reportType = new JComboBox<>(
            new String[]{"Class Summary", "Examination Results", "Student Performance"});

    private final JComboBox<Examination> examSelector = new JComboBox<>();
    private final JComboBox<Student> studentSelector = new JComboBox<>();

    private final JTextArea preview = new JTextArea();

    public ReportsPanel(
            AcademicService academicService,
            ResultQueryService resultQueryService) {

        this.academicService = academicService;
        this.resultQueryService = resultQueryService;

        setLayout(new BorderLayout(0, 18));
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        add(createHeader(), BorderLayout.NORTH);
        add(createContent(), BorderLayout.CENTER);

        configureListeners();
        refresh();
    }

    private JPanel createHeader() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);

        JLabel title = new JLabel("Academic Reports");
        title.setFont(SmartGradeTheme.HEADING_FONT);
        title.setForeground(SmartGradeTheme.TEXT);

        JLabel subtitle = new JLabel(
                "Generate, preview and export academic performance reports.");
        subtitle.setFont(SmartGradeTheme.BODY_FONT);
        subtitle.setForeground(SmartGradeTheme.SECONDARY_TEXT);

        panel.add(title);
        panel.add(Box.createVerticalStrut(6));
        panel.add(subtitle);

        return panel;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);

        JPanel controls = new JPanel(new GridBagLayout());
        controls.setBackground(SmartGradeTheme.WHITE);
        controls.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SmartGradeTheme.BORDER),
                new EmptyBorder(18, 18, 18, 18)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 7, 7, 7);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        controls.add(createLabel("Report Type"), gbc);

        gbc.gridx = 1;
        controls.add(reportType, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        controls.add(createLabel("Examination"), gbc);

        gbc.gridx = 1;
        controls.add(examSelector, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        controls.add(createLabel("Student"), gbc);

        gbc.gridx = 1;
        controls.add(studentSelector, gbc);

        JButton previewButton = new JButton("Generate Preview");
        JButton htmlButton = new JButton("Export HTML");
        JButton csvButton = new JButton("Export CSV");

        SmartGradeTheme.primaryButton(previewButton);
        SmartGradeTheme.primaryButton(htmlButton);
        SmartGradeTheme.primaryButton(csvButton);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        buttons.setOpaque(false);
        buttons.add(previewButton);
        buttons.add(htmlButton);
        buttons.add(csvButton);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        controls.add(buttons, gbc);

        preview.setEditable(false);
        preview.setFont(new Font("Consolas", Font.PLAIN, 13));
        preview.setLineWrap(true);
        preview.setWrapStyleWord(true);
        preview.setMargin(new Insets(16, 16, 16, 16));
        preview.setBackground(SmartGradeTheme.WHITE);
        preview.setForeground(SmartGradeTheme.TEXT);

        JScrollPane previewScroll = new JScrollPane(preview);
        previewScroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SmartGradeTheme.BORDER),
                BorderFactory.createTitledBorder("Report Preview")));

        content.add(controls, BorderLayout.NORTH);
        content.add(previewScroll, BorderLayout.CENTER);

        previewButton.addActionListener(event -> generatePreview());
        htmlButton.addActionListener(event -> exportReport(true));
        csvButton.addActionListener(event -> exportReport(false));

        return content;
    }

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SmartGradeTheme.BODY_FONT);
        label.setForeground(SmartGradeTheme.TEXT);
        return label;
    }

    private void configureListeners() {
        reportType.addActionListener(event -> {
            updateControlAvailability();
            generatePreview();
        });

        examSelector.addActionListener(event -> generatePreview());
        studentSelector.addActionListener(event -> generatePreview());
    }

    @Override
    public void refresh() {
        AcademicData data = academicService.snapshot();

        Examination previousExam = (Examination) examSelector.getSelectedItem();
        Student previousStudent = (Student) studentSelector.getSelectedItem();

        DefaultComboBoxModel<Examination> examModel = new DefaultComboBoxModel<>();
        data.examinations().stream()
                .sorted(java.util.Comparator.comparing(Examination::date))
                .forEach(examModel::addElement);
        examSelector.setModel(examModel);

        DefaultComboBoxModel<Student> studentModel = new DefaultComboBoxModel<>();
        data.students().stream()
                .sorted(java.util.Comparator.comparing(Student::name,
                        String.CASE_INSENSITIVE_ORDER))
                .forEach(studentModel::addElement);
        studentSelector.setModel(studentModel);

        if (previousExam != null) {
            for (int i = 0; i < examModel.getSize(); i++) {
                if (examModel.getElementAt(i).code().equals(previousExam.code())) {
                    examSelector.setSelectedIndex(i);
                    break;
                }
            }
        }

        if (previousStudent != null) {
            for (int i = 0; i < studentModel.getSize(); i++) {
                if (studentModel.getElementAt(i).rollNumber()
                        .equals(previousStudent.rollNumber())) {
                    studentSelector.setSelectedIndex(i);
                    break;
                }
            }
        }

        updateControlAvailability();
        generatePreview();
    }

    private void updateControlAvailability() {
        String selected = (String) reportType.getSelectedItem();

        examSelector.setEnabled("Examination Results".equals(selected));
        studentSelector.setEnabled("Student Performance".equals(selected));
    }

    private void generatePreview() {
        try {
            String report = generateTextReport();
            preview.setText(report);
            preview.setCaretPosition(0);
        } catch (RuntimeException exception) {
            preview.setText("Unable to generate report:\n" + exception.getMessage());
        }
    }

    private String generateTextReport() {
        AcademicData data = academicService.snapshot();
        String type = (String) reportType.getSelectedItem();

        if ("Examination Results".equals(type)) {
            Examination exam = (Examination) examSelector.getSelectedItem();

            if (exam == null) {
                return "Please create an examination first.";
            }

            StringBuilder output = new StringBuilder();
            output.append("EXAMINATION REPORT\n");
            output.append("==================\n\n");
            output.append("Examination: ").append(exam.name()).append("\n");
            output.append("Date: ").append(exam.date()).append("\n\n");

            List<ExamResult> results = resultQueryService.resultsFor(data, exam);

            for (ExamResult result : results) {
                output.append(result.student().rollNumber()).append(" | ")
                        .append(result.student().name()).append(" | ")
                        .append(result.totalScore()).append("/")
                        .append(result.totalMaximum()).append(" | ")
                        .append(format(result.percentage())).append(" | ")
                        .append(result.grade().map(g -> g.grade()).orElse("N/A"))
                        .append(" | ").append(result.status()).append("\n");
            }

            return output.toString();
        }

        if ("Student Performance".equals(type)) {
            Student student = (Student) studentSelector.getSelectedItem();

            if (student == null) {
                return "Please add a student first.";
            }

            StringBuilder output = new StringBuilder();
            output.append("STUDENT PERFORMANCE REPORT\n");
            output.append("==========================\n\n");
            output.append("Name: ").append(student.name()).append("\n");
            output.append("Roll Number: ").append(student.rollNumber()).append("\n\n");

            for (Examination exam : data.examinations()) {
                ExamResult result = resultQueryService.resultsFor(data, exam)
                        .stream()
                        .filter(r -> r.student().rollNumber()
                                .equals(student.rollNumber()))
                        .findFirst()
                        .orElse(null);

                if (result != null) {
                    output.append(exam.name()).append(" | ")
                            .append(format(result.percentage())).append(" | ")
                            .append(result.grade().map(g -> g.grade()).orElse("N/A"))
                            .append(" | ").append(result.status()).append("\n");
                }
            }

            return output.toString();
        }

        StringBuilder output = new StringBuilder();
        output.append("CLASS SUMMARY REPORT\n");
        output.append("====================\n\n");
        output.append("Total Students: ").append(data.students().size()).append("\n");
        output.append("Total Subjects: ").append(data.subjects().size()).append("\n");
        output.append("Total Examinations: ").append(data.examinations().size()).append("\n\n");
        output.append("STUDENT DIRECTORY\n\n");

        for (Student student : data.students()) {
            output.append(student.rollNumber()).append(" | ")
                    .append(student.name()).append("\n");
        }

        return output.toString();
    }

    private void exportReport(boolean html) {
        String content;

        try {
            content = html ? generateHtmlReport() : generateCsvReport();
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this,
                    "Could not generate report: " + exception.getMessage(),
                    "Report Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save Academic Report");

        String extension = html ? "html" : "csv";
        chooser.setSelectedFile(new java.io.File("SmartGrade_Report." + extension));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path destination = chooser.getSelectedFile().toPath();

        if (!destination.getFileName().toString().toLowerCase()
                .endsWith("." + extension)) {
            destination = destination.resolveSibling(
                    destination.getFileName() + "." + extension);
        }

        try {
            Files.writeString(destination, content, StandardCharsets.UTF_8);

            JOptionPane.showMessageDialog(this,
                    "Report exported successfully:\n" + destination,
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);

        } catch (IOException exception) {
            JOptionPane.showMessageDialog(this,
                    "Could not save report:\n" + exception.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String generateCsvReport() {
        AcademicData data = academicService.snapshot();
        String type = (String) reportType.getSelectedItem();
        StringBuilder csv = new StringBuilder();

        if ("Examination Results".equals(type)) {
            Examination exam = (Examination) examSelector.getSelectedItem();

            if (exam == null) {
                throw new IllegalStateException("No examination selected.");
            }

            csv.append("Roll Number,Student Name,Marks Obtained,Maximum Marks,Percentage,Grade,Status\n");

            for (ExamResult result : resultQueryService.resultsFor(data, exam)) {
                appendCsvRow(csv,
                        result.student().rollNumber(),
                        result.student().name(),
                        result.totalScore().toPlainString(),
                        result.totalMaximum().toPlainString(),
                        format(result.percentage()),
                        result.grade().map(g -> g.grade()).orElse("N/A"),
                        result.status().toString());
            }

        } else if ("Student Performance".equals(type)) {
            Student student = (Student) studentSelector.getSelectedItem();

            if (student == null) {
                throw new IllegalStateException("No student selected.");
            }

            csv.append("Examination,Date,Percentage,Grade,Status\n");

            for (Examination exam : data.examinations()) {
                resultQueryService.resultsFor(data, exam).stream()
                        .filter(r -> r.student().rollNumber()
                                .equals(student.rollNumber()))
                        .findFirst()
                        .ifPresent(result -> appendCsvRow(csv,
                                exam.name(),
                                exam.date().toString(),
                                format(result.percentage()),
                                result.grade().map(g -> g.grade()).orElse("N/A"),
                                result.status().toString()));
            }

        } else {
            csv.append("Roll Number,Student Name\n");

            for (Student student : data.students()) {
                appendCsvRow(csv, student.rollNumber(), student.name());
            }
        }

        return csv.toString();
    }

    private String generateHtmlReport() {
        String type = (String) reportType.getSelectedItem();
        String reportContent = generateTextReport();

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>SmartGrade Academic Report</title>
                    <style>
                        body {
                            font-family: Arial, sans-serif;
                            background: #f7f9fc;
                            color: #172033;
                            margin: 40px;
                        }
                        .container {
                            max-width: 1000px;
                            margin: auto;
                            background: white;
                            padding: 35px;
                            border-radius: 12px;
                        }
                        h1 { color: #1e3a8a; }
                        .subtitle { color: #64748b; }
                        pre {
                            white-space: pre-wrap;
                            line-height: 1.8;
                            font-family: Consolas, monospace;
                        }
                        .footer {
                            margin-top: 35px;
                            color: #64748b;
                            border-top: 1px solid #e2e8f0;
                            padding-top: 15px;
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <h1>SmartGrade</h1>
                        <p class="subtitle">Academic Performance Report</p>
                        <h2>""" + escapeHtml(type) + """
                        </h2>
                        <pre>""" + escapeHtml(reportContent) + """
                        </pre>
                        <div class="footer">
                            Generated by SmartGrade Student Grade Management System.
                        </div>
                    </div>
                </body>
                </html>
                """;
    }

    private String format(Optional<BigDecimal> value) {
        return value.map(v -> v.setScale(2, java.math.RoundingMode.HALF_UP)
                .toPlainString() + "%").orElse("N/A");
    }

    private void appendCsvRow(StringBuilder csv, String... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                csv.append(',');
            }

            String value = values[i] == null ? "" : values[i];

            // Prevent spreadsheet formula injection.
            if (value.matches("^[\\s]*[=+@].*")
                    || value.matches("^[\\s]*-.*")) {
                value = "'" + value;
            }

            csv.append('"')
                    .append(value.replace("\"", "\"\""))
                    .append('"');
        }

        csv.append('\n');
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}