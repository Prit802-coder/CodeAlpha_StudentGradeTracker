package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkKey;
import com.codealpha.smartgrade.domain.MarkRecord;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.domain.Subject;
import com.codealpha.smartgrade.domain.SubjectStatistics;
import com.codealpha.smartgrade.service.AcademicService;
import com.codealpha.smartgrade.service.ResultQueryService;
import com.codealpha.smartgrade.service.SubjectAnalyticsService;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

public final class AnalyticsPanel extends JPanel implements RefreshablePanel {

    private static final long serialVersionUID = 1L;

    private final AcademicService academicService;
    private final ResultQueryService resultQueryService;
    private final SubjectAnalyticsService analyticsService;

    private final JComboBox<Examination> examSelector = new JComboBox<>();

    private final JLabel averageValue = new JLabel("N/A");
    private final JLabel passRateValue = new JLabel("N/A");
    private final JLabel highestValue = new JLabel("N/A");
    private final JLabel lowestValue = new JLabel("N/A");

    private final DefaultTableModel subjectModel = readOnlyModel(
            "Subject",
            "Average",
            "Median",
            "Highest",
            "Lowest",
            "Std. Deviation",
            "Pass Rate"
    );

    private final DefaultTableModel attendanceModel = readOnlyModel(
            "Subject",
            "Scored",
            "Absent",
            "Missing"
    );

    private final JTable subjectTable = new JTable(subjectModel);
    private final JTable attendanceTable = new JTable(attendanceModel);

    public AnalyticsPanel(
            AcademicService academicService,
            ResultQueryService resultQueryService,
            SubjectAnalyticsService analyticsService) {

        this.academicService = academicService;
        this.resultQueryService = resultQueryService;
        this.analyticsService = analyticsService;

        setLayout(new BorderLayout(0, 18));
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);

        examSelector.addActionListener(event -> loadAnalytics());

        refresh();
    }

    private JPanel buildHeader() {

        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);

        JLabel title = new JLabel("Academic Analytics");
        title.setFont(SmartGradeTheme.HEADING_FONT);
        title.setForeground(SmartGradeTheme.TEXT);

        JLabel subtitle = new JLabel(
                "Understand class performance and identify subject-level patterns."
        );
        subtitle.setForeground(SmartGradeTheme.SECONDARY_TEXT);

        JPanel titlePanel = new JPanel(new BorderLayout(0, 5));
        titlePanel.setOpaque(false);
        titlePanel.add(title, BorderLayout.NORTH);
        titlePanel.add(subtitle, BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.setOpaque(false);

        controls.add(new JLabel("Select examination:"));

        examSelector.setPreferredSize(new java.awt.Dimension(250, 34));

        controls.add(examSelector);

        header.add(titlePanel, BorderLayout.NORTH);
        header.add(controls, BorderLayout.CENTER);

        return header;
    }

    private JPanel buildContent() {

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);

        JPanel cards = new JPanel(new java.awt.GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);

        cards.add(metricCard("Class Average", averageValue));
        cards.add(metricCard("Pass Rate", passRateValue));
        cards.add(metricCard("Highest Score", highestValue));
        cards.add(metricCard("Lowest Score", lowestValue));

        JPanel tables = new JPanel(new java.awt.GridLayout(2, 1, 0, 16));
        tables.setOpaque(false);

        SmartGradeTheme.styleTable(subjectTable);
        SmartGradeTheme.styleTable(attendanceTable);

        tables.add(section(
                "Subject Performance Analysis",
                new JScrollPane(subjectTable)
        ));

        tables.add(section(
                "Mark Completion Overview",
                new JScrollPane(attendanceTable)
        ));

        content.add(cards, BorderLayout.NORTH);
        content.add(tables, BorderLayout.CENTER);

        return content;
    }

    private JPanel metricCard(String title, JLabel value) {

        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(SmartGradeTheme.WHITE);

        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SmartGradeTheme.BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        JLabel heading = new JLabel(title);
        heading.setForeground(SmartGradeTheme.SECONDARY_TEXT);

        value.setFont(new Font("Segoe UI Semibold", Font.BOLD, 25));
        value.setForeground(SmartGradeTheme.PRIMARY);

        card.add(heading, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);

        return card;
    }

    private JPanel section(String title, Component component) {

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(SmartGradeTheme.WHITE);

        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SmartGradeTheme.BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        JLabel heading = new JLabel(title);
        heading.setFont(SmartGradeTheme.BODY_FONT.deriveFont(Font.BOLD));
        heading.setForeground(SmartGradeTheme.TEXT);

        panel.add(heading, BorderLayout.NORTH);
        panel.add(component, BorderLayout.CENTER);

        return panel;
    }

    private void loadAnalytics() {

        subjectModel.setRowCount(0);
        attendanceModel.setRowCount(0);

        Examination examination =
                (Examination) examSelector.getSelectedItem();

        if (examination == null) {
            clearMetrics();
            return;
        }

        AcademicData data = academicService.snapshot();

        boolean configured = data.examSubjects().stream()
        .anyMatch(item ->
                item.examCode().equals(examination.code())
        );

        if (!configured || data.students().isEmpty()) {
            clearMetrics();

            subjectModel.addRow(new Object[]{
                    "Configure examination maxima and add students.",
                    "", "", "", "", "", ""
            });

            return;
        }

        List<ExamResult> results =
                resultQueryService.resultsFor(data, examination);

        resultQueryService.classAverage(results).ifPresentOrElse(
                average -> averageValue.setText(average + "%"),
                () -> averageValue.setText("N/A")
        );

        List<BigDecimal> percentages = results.stream()
                .filter(result -> result.percentage().isPresent())
                .map(result -> result.percentage().orElseThrow())
                .toList();

        if (percentages.isEmpty()) {
            passRateValue.setText("N/A");
            highestValue.setText("N/A");
            lowestValue.setText("N/A");
        } else {

            long passed = results.stream()
                    .filter(result ->
                            result.status()
                                    == com.codealpha.smartgrade.domain.ExamResultStatus.PASS
                    )
                    .count();

            BigDecimal rate = BigDecimal.valueOf(passed)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(
                            BigDecimal.valueOf(percentages.size()),
                            2,
                            RoundingMode.HALF_UP
                    );

            passRateValue.setText(rate + "%");

            highestValue.setText(
                    percentages.stream()
                            .max(BigDecimal::compareTo)
                            .orElseThrow() + "%"
            );

            lowestValue.setText(
                    percentages.stream()
                            .min(BigDecimal::compareTo)
                            .orElseThrow() + "%"
            );
        }

        List<SubjectStatistics> statistics =
                analyticsService.analyze(data, examination.code());

        for (SubjectStatistics item : statistics) {

            BigDecimal maximum = data.examSubjects().stream()
                    .filter(examSubject ->
                            examSubject.examCode().equals(examination.code())
                                    && examSubject.subjectCode()
                                    .equals(item.subject().code())
                    )
                    .map(examSubject -> examSubject.maximumMarks())
                    .findFirst()
                    .orElse(BigDecimal.ZERO);

            List<BigDecimal> scoredMarks = data.marks().stream()
                    .filter(record ->
                            record.key().examCode().equals(examination.code())
                                    && record.key().subjectCode()
                                    .equals(item.subject().code())
                                    && record.mark().status() == MarkStatus.SCORED
                    )
                    .map(record -> record.mark().score())
                    .sorted()
                    .toList();

            String highest = scoredMarks.isEmpty()
                    ? "N/A"
                    : scoredMarks.get(scoredMarks.size() - 1)
                    + " / " + maximum;

            String lowest = scoredMarks.isEmpty()
                    ? "N/A"
                    : scoredMarks.get(0)
                    + " / " + maximum;

            subjectModel.addRow(new Object[]{
                    item.subject().name(),
                    UiFormat.number(item.average()),
                    UiFormat.number(item.median()),
                    highest,
                    lowest,
                    UiFormat.number(item.populationStandardDeviation()),
                    UiFormat.percentage(item.passRate())
            });

            attendanceModel.addRow(new Object[]{
                    item.subject().name(),
                    item.scoredCount(),
                    item.absentCount(),
                    item.missingCount()
            });
        }
    }

    private void clearMetrics() {
        averageValue.setText("N/A");
        passRateValue.setText("N/A");
        highestValue.setText("N/A");
        lowestValue.setText("N/A");
    }

    @Override
    public void refresh() {

        String previousCode = null;

        Examination previous =
                (Examination) examSelector.getSelectedItem();

        if (previous != null) {
            previousCode = previous.code();
        }

        AcademicData data = academicService.snapshot();

        DefaultComboBoxModel<Examination> model =
                new DefaultComboBoxModel<>();

        data.examinations().stream()
                .sorted(Comparator.comparing(Examination::date))
                .forEach(model::addElement);

        examSelector.setModel(model);

        examSelector.setRenderer(new DefaultListCellRenderer() {

            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(
                    javax.swing.JList<?> list,
                    Object value,
                    int index,
                    boolean selected,
                    boolean focused) {

                super.getListCellRendererComponent(
                        list, value, index, selected, focused
                );

                if (value instanceof Examination exam) {
                    setText(exam.name() + " (" + exam.code() + ")");
                }

                return this;
            }
        });

        if (previousCode != null) {
            for (int i = 0; i < model.getSize(); i++) {
                if (model.getElementAt(i).code().equals(previousCode)) {
                    examSelector.setSelectedIndex(i);
                    return;
                }
            }
        }

        if (model.getSize() > 0) {
            examSelector.setSelectedIndex(0);
        } else {
            loadAnalytics();
        }
    }

    private static DefaultTableModel readOnlyModel(String... columns) {

        return new DefaultTableModel(columns, 0) {

            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}