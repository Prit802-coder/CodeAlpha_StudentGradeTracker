package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkChangeSource;
import com.codealpha.smartgrade.domain.MarkHistoryEntry;
import com.codealpha.smartgrade.domain.MarkKey;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.repository.CsvCodec;
import com.codealpha.smartgrade.repository.CsvDataRepository;
import com.codealpha.smartgrade.service.AcademicService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Supports validated CSV mark imports and displays the complete mark history.
 */
public final class ImportHistoryPanel extends JPanel implements RefreshablePanel {

    private static final List<String> CSV_HEADER = List.of(
            "rollNumber", "examCode", "subjectCode", "status", "score"
    );

    private final AcademicService academicService;
    private final CsvDataRepository repository;
    private final Runnable afterChange;

    private final DefaultTableModel previewModel = new DefaultTableModel(
            new Object[]{"Row", "Roll Number", "Exam", "Subject", "Status", "Score", "Validation"},
            0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"Date & Time", "Roll Number", "Student", "Exam",
                    "Subject", "Previous Mark", "New Mark", "Source"},
            0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable previewTable = new JTable(previewModel);
    private final JTable historyTable = new JTable(historyModel);

    private final JLabel fileLabel = new JLabel("No CSV file selected");
    private final JLabel summaryLabel = new JLabel("Select a CSV file to begin.");
    private final JButton importButton = new JButton("Import Valid Records");

    private final JTextField historySearch = new JTextField(20);

    private Map<MarkKey, Mark> pendingMarks = new LinkedHashMap<>();
    private int invalidRows;
    private boolean previewReady;

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
                    .withZone(ZoneId.systemDefault());

    /**
     * Creates the CSV import and audit history screen.
     *
     * @param academicService validated academic operations
     * @param repository persistence and backup information
     * @param afterChange refresh callback for other screens
     */
    public ImportHistoryPanel(
            AcademicService academicService,
            CsvDataRepository repository,
            Runnable afterChange) {

        this.academicService = academicService;
        this.repository = repository;
        this.afterChange = afterChange;

        setLayout(new BorderLayout(0, 14));
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 24, 24));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);

        SmartGradeTheme.styleTable(previewTable);
        SmartGradeTheme.styleTable(historyTable);

        refresh();
    }

    @Override
    public void refresh() {
        loadHistory();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(10, 10));
        header.setOpaque(false);

        JPanel titlePanel = new JPanel(new BorderLayout(0, 5));
        titlePanel.setOpaque(false);

        JLabel title = new JLabel("Import & Change History");
        title.setFont(SmartGradeTheme.HEADING_FONT);
        title.setForeground(SmartGradeTheme.TEXT);

        JLabel subtitle = new JLabel(
                "Import academic records from CSV and track every saved mark change."
        );
        subtitle.setForeground(SmartGradeTheme.SECONDARY_TEXT);

        titlePanel.add(title, BorderLayout.NORTH);
        titlePanel.add(subtitle, BorderLayout.SOUTH);

        header.add(titlePanel, BorderLayout.CENTER);
        return header;
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("CSV Import", buildImportTab());
        tabs.addTab("Mark History", buildHistoryTab());

        return tabs;
    }

    private JPanel buildImportTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 14));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 8, 8, 8));

        JPanel top = new JPanel(new BorderLayout(10, 10));
        top.setOpaque(false);

        JPanel fileControls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        fileControls.setOpaque(false);

        JButton browseButton = new JButton("Choose CSV File");
        SmartGradeTheme.primaryButton(browseButton);

        browseButton.addActionListener(event -> chooseFile());

        fileControls.add(browseButton);
        fileControls.add(fileLabel);

        top.add(fileControls, BorderLayout.NORTH);

        summaryLabel.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        top.add(summaryLabel, BorderLayout.SOUTH);

        panel.add(top, BorderLayout.NORTH);

        panel.add(new JScrollPane(previewTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);

        JButton clearButton = new JButton("Clear Preview");
        clearButton.addActionListener(event -> clearPreview());

        SmartGradeTheme.primaryButton(importButton);
        importButton.setEnabled(false);
        importButton.addActionListener(event -> confirmImport());

        bottom.add(clearButton);
        bottom.add(importButton);

        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel buildHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 12));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 8, 8, 8));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.setOpaque(false);

        controls.add(new JLabel("Search history:"));
        controls.add(historySearch);

        JButton searchButton = new JButton("Search");
        JButton resetButton = new JButton("Reset");

        searchButton.addActionListener(event -> filterHistory());
        resetButton.addActionListener(event -> {
            historySearch.setText("");
            loadHistory();
        });

        controls.add(searchButton);
        controls.add(resetButton);

        panel.add(controls, BorderLayout.NORTH);
        panel.add(new JScrollPane(historyTable), BorderLayout.CENTER);

        return panel;
    }

    
private void chooseFile() {
    JFileChooser chooser = new JFileChooser();
    chooser.setDialogTitle("Select SmartGrade CSV File");
    chooser.setFileFilter(
            new FileNameExtensionFilter("CSV files (*.csv)", "csv")
    );

    if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
        Path selectedFile = chooser.getSelectedFile().toPath();

        try {
            previewFile(selectedFile);

        } catch (IOException | RuntimeException exception) {
            clearPreview();

            fileLabel.setText(selectedFile.getFileName().toString());

            JOptionPane.showMessageDialog(
                    this,
                    "Could not preview the selected CSV file.\n\n"
                            + safeMessage(exception)
                            + "\n\nExpected header:\n"
                            + CsvCodec.encodeRecord(CSV_HEADER),
                    "CSV Preview Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}


    private void previewFile(Path file) throws IOException {
        clearPreview();

        fileLabel.setText(file.getFileName().toString());

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);

        if (lines.isEmpty()) {
            throw new IllegalArgumentException("The CSV file is empty.");
        }

        String headerLine = lines.get(0);
        if (headerLine.startsWith("\uFEFF")) {
            headerLine = headerLine.substring(1);
        }

        List<String> header = CsvCodec.parseRecord(headerLine);

        if (!header.equals(CSV_HEADER)) {
            throw new IllegalArgumentException(
                    "Invalid CSV header.\nExpected:\n"
                            + CsvCodec.encodeRecord(CSV_HEADER)
            );
        }

        AcademicData data = academicService.snapshot();

        Set<MarkKey> encounteredKeys = new HashSet<>();

        for (int index = 1; index < lines.size(); index++) {
            int rowNumber = index + 1;
            String line = lines.get(index);

            if (line.isBlank()) {
                continue;
            }

            try {
                List<String> fields = CsvCodec.parseRecord(line);

                if (fields.size() != 5) {
                    throw new IllegalArgumentException(
                            "Expected 5 fields but found " + fields.size() + "."
                    );
                }

                String rollNumber = fields.get(0).trim();
                String examCode = fields.get(1).trim();
                String subjectCode = fields.get(2).trim();
                String statusText = fields.get(3).trim();
                String scoreText = fields.get(4).trim();

                if (rollNumber.isEmpty() || examCode.isEmpty() || subjectCode.isEmpty()) {
                    throw new IllegalArgumentException(
                            "Roll number, exam code and subject code are required."
                    );
                }

                MarkStatus status;

                try {
                    status = MarkStatus.valueOf(statusText);
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException(
                            "Invalid status. Use SCORED, ABSENT or NOT_ENTERED."
                    );
                }

                MarkKey key = new MarkKey(rollNumber, examCode, subjectCode);

                if (!encounteredKeys.add(key)) {
                    throw new IllegalArgumentException(
                            "Duplicate mark record in CSV file."
                    );
                }

                if (data.students().stream().noneMatch(
                        student -> student.rollNumber().equals(rollNumber))) {
                    throw new IllegalArgumentException(
                            "Unknown student roll number: " + rollNumber
                    );
                }

                if (data.examinations().stream().noneMatch(
                        exam -> exam.code().equals(examCode))) {
                    throw new IllegalArgumentException(
                            "Unknown examination code: " + examCode
                    );
                }

                if (data.subjects().stream().noneMatch(
                        subject -> subject.code().equals(subjectCode))) {
                    throw new IllegalArgumentException(
                            "Unknown subject code: " + subjectCode
                    );
                }

                ExamSubject examSubject = data.examSubjects().stream()
                        .filter(item -> item.examCode().equals(examCode)
                                && item.subjectCode().equals(subjectCode))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException(
                                "No maximum marks configured for this exam and subject."
                        ));

                Mark mark;

                if (status == MarkStatus.SCORED) {
                    if (scoreText.isEmpty()) {
                        throw new IllegalArgumentException(
                                "A score is required for SCORED status."
                        );
                    }

                    BigDecimal score;

                    try {
                        score = new BigDecimal(scoreText);
                    } catch (NumberFormatException exception) {
                        throw new IllegalArgumentException(
                                "Score must be a valid number."
                        );
                    }

                    if (score.scale() > 2) {
                        throw new IllegalArgumentException(
                                "Score cannot have more than two decimal places."
                        );
                    }

                    if (score.compareTo(BigDecimal.ZERO) < 0
                            || score.compareTo(examSubject.maximumMarks()) > 0) {
                        throw new IllegalArgumentException(
                                "Score must be between 0 and "
                                        + examSubject.maximumMarks().toPlainString() + "."
                        );
                    }

                    mark = Mark.scored(score);

                } else {
                    if (!scoreText.isEmpty()) {
                        throw new IllegalArgumentException(
                                "Score must be empty for " + status + " status."
                        );
                    }

                    mark = status == MarkStatus.ABSENT
                            ? Mark.absent()
                            : Mark.notEntered();
                }

                pendingMarks.put(key, mark);

                previewModel.addRow(new Object[]{
                        rowNumber,
                        rollNumber,
                        examCode,
                        subjectCode,
                        status,
                        scoreText,
                        "VALID"
                });

            } catch (RuntimeException exception) {
                invalidRows++;

                previewModel.addRow(new Object[]{
                        rowNumber,
                        "",
                        "",
                        "",
                        "",
                        "",
                        "INVALID: " + safeMessage(exception)
                });
            }
        }

        previewReady = true;
        importButton.setEnabled(!pendingMarks.isEmpty());

        summaryLabel.setText(
                "Valid: " + pendingMarks.size()
                        + " | Invalid: " + invalidRows
                        + " | Total processed: " + (pendingMarks.size() + invalidRows)
        );

        if (pendingMarks.isEmpty()) {
            importButton.setEnabled(false);
        }
    }

    private void confirmImport() {
        if (!previewReady || pendingMarks.isEmpty()) {
            return;
        }

        String message = "You are about to import "
                + pendingMarks.size() + " valid mark record(s).\n\n"
                + invalidRows + " invalid row(s) will be skipped.\n\n"
                + "A backup will be created automatically before saving.\n"
                + "Continue?";

        int answer = JOptionPane.showConfirmDialog(
                this,
                message,
                "Confirm CSV Import",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            int changed = academicService.setMarks(
                    pendingMarks,
                    MarkChangeSource.IMPORT
            );

            JOptionPane.showMessageDialog(
                    this,
                    changed + " mark change(s) imported successfully.\n\n"
                            + "Invalid rows skipped: " + invalidRows
                            + "\nBackup count: " + repository.backups().size(),
                    "Import Successful",
                    JOptionPane.INFORMATION_MESSAGE
            );

            clearPreview();
            loadHistory();
            afterChange.run();

        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Import could not be completed.\n\n"
                            + safeMessage(exception)
                            + "\n\nNo partial import was committed.",
                    "Import Failed",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void clearPreview() {
        previewModel.setRowCount(0);
        pendingMarks = new LinkedHashMap<>();
        invalidRows = 0;
        previewReady = false;

        fileLabel.setText("No CSV file selected");
        summaryLabel.setText("Select a CSV file to begin.");
        importButton.setEnabled(false);
    }

    private void loadHistory() {
        historyModel.setRowCount(0);

        AcademicData data = academicService.snapshot();

        Map<String, String> studentNames = new LinkedHashMap<>();
        data.students().forEach(student ->
                studentNames.put(student.rollNumber(), student.name()));

        Map<String, String> examNames = new LinkedHashMap<>();
        data.examinations().forEach(exam ->
                examNames.put(exam.code(), exam.name()));

        Map<String, String> subjectNames = new LinkedHashMap<>();
        data.subjects().forEach(subject ->
                subjectNames.put(subject.code(), subject.name()));

        List<MarkHistoryEntry> entries = new ArrayList<>(data.markHistory());

        entries.sort(Comparator.comparing(
                MarkHistoryEntry::changedAt
        ).reversed());

        for (MarkHistoryEntry entry : entries) {
            historyModel.addRow(new Object[]{
                    dateFormatter.format(entry.changedAt()),
                    entry.key().rollNumber(),
                    studentNames.getOrDefault(entry.key().rollNumber(), "Deleted student"),
                    examNames.getOrDefault(entry.key().examCode(), entry.key().examCode()),
                    subjectNames.getOrDefault(entry.key().subjectCode(), entry.key().subjectCode()),
                    displayMark(entry.oldMark()),
                    displayMark(entry.newMark()),
                    entry.source().name()
            });
        }

        filterHistory();
    }

    private void filterHistory() {
        String query = historySearch.getText().trim().toLowerCase();

        if (query.isEmpty()) {
            return;
        }

        DefaultTableModel filtered = new DefaultTableModel(
                new Object[]{"Date & Time", "Roll Number", "Student", "Exam",
                        "Subject", "Previous Mark", "New Mark", "Source"},
                0
        );

        for (int row = 0; row < historyModel.getRowCount(); row++) {
            boolean matches = false;

            for (int column = 0; column < historyModel.getColumnCount(); column++) {
                Object value = historyModel.getValueAt(row, column);

                if (value != null && value.toString().toLowerCase().contains(query)) {
                    matches = true;
                    break;
                }
            }

            if (matches) {
                Object[] values = new Object[historyModel.getColumnCount()];

                for (int column = 0; column < values.length; column++) {
                    values[column] = historyModel.getValueAt(row, column);
                }

                filtered.addRow(values);
            }
        }

        historyTable.setModel(filtered);
        SmartGradeTheme.styleTable(historyTable);
    }

    private String displayMark(Mark mark) {
        if (mark == null) {
            return "Not previously entered";
        }

        if (mark.status() == MarkStatus.SCORED) {
            return mark.score().toPlainString();
        }

        return mark.status().name();
    }

    private String safeMessage(Throwable exception) {
        String message = exception.getMessage();

        return message == null || message.isBlank()
                ? exception.getClass().getSimpleName()
                : message;
    }
}