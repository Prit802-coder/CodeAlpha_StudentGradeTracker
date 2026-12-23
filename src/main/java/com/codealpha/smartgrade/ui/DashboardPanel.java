package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.StudentWarning;
import com.codealpha.smartgrade.domain.SubjectStatistics;
import com.codealpha.smartgrade.domain.WarningStatus;
import com.codealpha.smartgrade.service.AcademicService;
import com.codealpha.smartgrade.service.ResultQueryService;
import com.codealpha.smartgrade.service.SubjectAnalyticsService;
import com.codealpha.smartgrade.service.WarningService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Data-backed class dashboard with empty states instead of placeholder metrics.
 */
public final class DashboardPanel extends JPanel implements RefreshablePanel {
    private final AcademicService academicService;
    private final ResultQueryService resultQueryService;
    private final SubjectAnalyticsService subjectAnalyticsService;
    private final WarningService warningService;
    private final Runnable openStudents;
    private final JLabel studentCount = new JLabel("0");
    private final JLabel classAverage = new JLabel("N/A");
    private final JLabel passRate = new JLabel("N/A");
    private final JLabel attentionCount = new JLabel("0");
    private final JLabel chartEmptyState = new JLabel("Add examinations and saved marks to view class trends.");
    private final TrendChart trendChart = new TrendChart();
    private final DefaultTableModel subjectModel = readOnlyModel(
            "Subject", "Average", "Median", "Std. deviation", "Pass rate", "Scored / absent / missing");
    private final DefaultTableModel warningModel = readOnlyModel("Student", "Level", "Reason");
    private final DefaultTableModel activityModel = readOnlyModel("Time", "Student", "Change", "Source");

    /**
     * Creates a dashboard from actual persisted academic records.
     *
     * @param academicService current class data
     * @param resultQueryService exam result calculations
     * @param subjectAnalyticsService subject statistics
     * @param warningService explainable academic warnings
     * @param openStudents navigation callback for class action
     */
    public DashboardPanel(
            AcademicService academicService,
            ResultQueryService resultQueryService,
            SubjectAnalyticsService subjectAnalyticsService,
            WarningService warningService,
            Runnable openStudents) {
        this.academicService = academicService;
        this.resultQueryService = resultQueryService;
        this.subjectAnalyticsService = subjectAnalyticsService;
        this.warningService = warningService;
        this.openStudents = openStudents;
        setLayout(new BorderLayout(0, 18));
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));
        add(buildWelcome(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
        refresh();
    }

    /**
     * Recalculates cards and tables from the latest academic snapshot.
     */
    @Override
    public void refresh() {
        AcademicData data = academicService.snapshot();
        studentCount.setText(Integer.toString(data.students().size()));
        List<StudentWarning> warnings = warningService.assess(data);
        long attention = warnings.stream()
                .filter(warning -> warning.status() == WarningStatus.HIGH
                        || warning.status() == WarningStatus.WATCH)
                .count();
        attentionCount.setText(Long.toString(attention));
        warningModel.setRowCount(0);
        warnings.stream()
                .filter(warning -> warning.status() == WarningStatus.HIGH
                        || warning.status() == WarningStatus.WATCH)
                .limit(5)
                .forEach(warning -> warningModel.addRow(new Object[]{
                        warning.student().name(),
                        warning.status().name(),
                        warning.flags().stream().map(flag -> flag.message()).findFirst().orElse("")
                }));

        List<Examination> exams = data.examinations().stream()
                .sorted(Comparator.comparing(Examination::date).thenComparing(Examination::code))
                .toList();
        trendChart.setPoints(exams.stream().map(exam -> {
            List<ExamResult> results = resultQueryService.resultsFor(data, exam);
            return new TrendPoint(exam.name(), resultQueryService.classAverage(results));
        }).toList());
        chartEmptyState.setVisible(exams.isEmpty()
                || trendChart.points().stream().noneMatch(point -> point.average().isPresent()));
        trendChart.setVisible(!chartEmptyState.isVisible());

        Optional<Examination> latestExam = exams.stream().reduce((first, second) -> second);
        if (latestExam.isPresent()) {
            List<ExamResult> results = resultQueryService.resultsFor(data, latestExam.orElseThrow());
            Optional<BigDecimal> average = resultQueryService.classAverage(results);
            classAverage.setText(UiFormat.percentage(average));
            List<ExamResult> complete = results.stream()
                    .filter(result -> result.percentage().isPresent()).toList();
            if (complete.isEmpty()) {
                passRate.setText("N/A");
            } else {
                long passed = complete.stream().filter(result ->
                        result.status() == com.codealpha.smartgrade.domain.ExamResultStatus.PASS).count();
                passRate.setText(BigDecimal.valueOf(passed).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(complete.size()), 2, java.math.RoundingMode.HALF_UP)
                        .toPlainString() + "%");
            }
            refreshSubjectTable(data, latestExam.orElseThrow());
        } else {
            classAverage.setText("N/A");
            passRate.setText("N/A");
            subjectModel.setRowCount(0);
        }
        refreshActivity(data);
    }

    private JPanel buildWelcome() {
        JPanel welcome = new JPanel(new BorderLayout(0, 8));
        welcome.setOpaque(false);
        JLabel title = new JLabel("Welcome to SmartGrade");
        title.setFont(SmartGradeTheme.HEADING_FONT);
        title.setForeground(SmartGradeTheme.TEXT);
        JLabel subtitle = new JLabel("A clear view of your class's academic progress.");
        subtitle.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        welcome.add(title, BorderLayout.NORTH);
        welcome.add(subtitle, BorderLayout.CENTER);
        JPanel cards = new JPanel(new java.awt.GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(metricCard("Total students", studentCount, SmartGradeTheme.PRIMARY));
        cards.add(metricCard("Class average", classAverage, SmartGradeTheme.DARK_BLUE));
        cards.add(metricCard("Pass rate", passRate, SmartGradeTheme.SUCCESS));
        JPanel attention = metricCard("Students requiring attention", attentionCount, SmartGradeTheme.WARNING);
        JButton view = new JButton("View students");
        view.addActionListener(event -> openStudents.run());
        attention.add(view, BorderLayout.SOUTH);
        cards.add(attention);
        JPanel outer = new JPanel(new BorderLayout(0, 16));
        outer.setOpaque(false);
        outer.add(welcome, BorderLayout.NORTH);
        outer.add(cards, BorderLayout.CENTER);
        return outer;
    }

    private JPanel buildContent() {
        JPanel body = new JPanel(new java.awt.GridBagLayout());
        body.setOpaque(false);
        java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
        constraints.fill = java.awt.GridBagConstraints.BOTH;
        constraints.weightx = 1;
        constraints.weighty = 0.55;
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.gridwidth = 2;
        constraints.insets = new java.awt.Insets(0, 0, 14, 0);
        body.add(section("Overall class performance", buildChartArea()), constraints);

        constraints.gridwidth = 1;
        constraints.weighty = 0.45;
        constraints.gridy = 1;
        constraints.insets = new java.awt.Insets(0, 0, 14, 14);
        body.add(section("Subject performance", new JScrollPane(new JTable(subjectModel))), constraints);
        constraints.gridx = 1;
        constraints.insets = new java.awt.Insets(0, 0, 14, 0);
        body.add(section("Students requiring attention", new JScrollPane(new JTable(warningModel))), constraints);

        constraints.gridx = 0;
        constraints.gridy = 2;
        constraints.insets = new java.awt.Insets(0, 0, 0, 14);
        body.add(section("Recent mark activity", new JScrollPane(new JTable(activityModel))), constraints);
        constraints.gridx = 1;
        JTextArea guidance = new JTextArea(
                "Start by adding students, subjects and examinations. "
                        + "Class metrics appear once marks are saved.");
        guidance.setWrapStyleWord(true);
        guidance.setLineWrap(true);
        guidance.setEditable(false);
        guidance.setOpaque(false);
        guidance.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        constraints.insets = new java.awt.Insets(0, 0, 0, 0);
        body.add(section("Getting started", guidance), constraints);
        return body;
    }

    private JPanel buildChartArea() {
        JPanel chartArea = new JPanel(new BorderLayout());
        chartArea.setBackground(SmartGradeTheme.WHITE);
        chartArea.add(trendChart, BorderLayout.CENTER);
        chartArea.add(chartEmptyState, BorderLayout.NORTH);
        chartEmptyState.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
        chartEmptyState.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        return chartArea;
    }

    private JPanel metricCard(String title, JLabel value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(SmartGradeTheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 0, SmartGradeTheme.BORDER),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(SmartGradeTheme.BORDER),
                        BorderFactory.createEmptyBorder(16, 16, 14, 16))));
        JLabel label = new JLabel(title);
        label.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        value.setFont(new Font("Segoe UI Semibold", Font.BOLD, 25));
        value.setForeground(accent);
        card.add(label, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel section(String title, java.awt.Component content) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(SmartGradeTheme.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SmartGradeTheme.BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        JLabel heading = new JLabel(title);
        heading.setFont(SmartGradeTheme.BODY_FONT.deriveFont(Font.BOLD));
        heading.setForeground(SmartGradeTheme.TEXT);
        panel.add(heading, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        if (content instanceof JScrollPane scrollPane && scrollPane.getViewport().getView() instanceof JTable table) {
            SmartGradeTheme.styleTable(table);
        }
        return panel;
    }

    private void refreshSubjectTable(AcademicData data, Examination examination) {
        subjectModel.setRowCount(0);
        boolean allMaximaConfigured = data.subjects().stream().allMatch(subject ->
                data.examSubjects().stream().anyMatch(item -> item.examCode().equals(examination.code())
                        && item.subjectCode().equals(subject.code())));
        if (!allMaximaConfigured) {
            subjectModel.addRow(new Object[]{"Configure subject maxima to view analysis.", "", "", "", "", ""});
            return;
        }
        for (SubjectStatistics statistics : subjectAnalyticsService.analyze(data, examination.code())) {
            subjectModel.addRow(new Object[]{
                    statistics.subject().name(),
                    UiFormat.number(statistics.average()),
                    UiFormat.number(statistics.median()),
                    UiFormat.number(statistics.populationStandardDeviation()
                            .map(value -> value.setScale(2, java.math.RoundingMode.HALF_UP))),
                    UiFormat.percentage(statistics.passRate()),
                    statistics.scoredCount() + " / " + statistics.absentCount() + " / " + statistics.missingCount()
            });
        }
    }

    private void refreshActivity(AcademicData data) {
        activityModel.setRowCount(0);
        data.markHistory().stream()
                .sorted(Comparator.comparing(com.codealpha.smartgrade.domain.MarkHistoryEntry::changedAt).reversed())
                .limit(8)
                .forEach(entry -> {
                    String studentName = data.students().stream()
                            .filter(student -> student.rollNumber().equals(entry.key().rollNumber()))
                            .map(student -> student.name() + " (" + student.rollNumber() + ")")
                            .findFirst().orElse(entry.key().rollNumber());
                    activityModel.addRow(new Object[]{
                            DateTimeFormatter.ofPattern("MMM d, HH:mm").format(
                                    entry.changedAt().atZone(java.time.ZoneId.systemDefault())),
                            studentName,
                            entry.oldMark() == null ? "Initial mark saved"
                                    : entry.oldMark().status() + " → " + entry.newMark().status(),
                            entry.source().name()
                    });
                });
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private record TrendPoint(String label, Optional<BigDecimal> average) {
    }

    private static final class TrendChart extends JPanel {
        private List<TrendPoint> points = List.of();

        private TrendChart() {
            setBackground(SmartGradeTheme.WHITE);
            setPreferredSize(new Dimension(520, 200));
        }

        private void setPoints(List<TrendPoint> points) {
            this.points = new ArrayList<>(points);
            repaint();
        }

        private List<TrendPoint> points() {
            return points;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            List<TrendPoint> measured = points.stream().filter(point -> point.average().isPresent()).toList();
            if (measured.isEmpty()) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int left = 44;
                int right = getWidth() - 24;
                int top = 20;
                int bottom = getHeight() - 38;
                g.setColor(SmartGradeTheme.BORDER);
                for (int tick = 0; tick <= 4; tick++) {
                    int y = bottom - (bottom - top) * tick / 4;
                    g.drawLine(left, y, right, y);
                    g.setColor(SmartGradeTheme.SECONDARY_TEXT);
                    g.drawString((tick * 25) + "%", 8, y + 4);
                    g.setColor(SmartGradeTheme.BORDER);
                }
                g.setColor(SmartGradeTheme.PRIMARY);
                g.setStroke(new java.awt.BasicStroke(2.5f));
                int previousX = -1;
                int previousY = -1;
                int count = measured.size();
                for (int index = 0; index < count; index++) {
                    TrendPoint point = measured.get(index);
                    int x = count == 1 ? (left + right) / 2 : left + (right - left) * index / (count - 1);
                    double percent = point.average().orElseThrow().doubleValue();
                    int y = bottom - (int) Math.round((bottom - top) * percent / 100);
                    if (previousX >= 0) {
                        g.drawLine(previousX, previousY, x, y);
                    }
                    g.fillOval(x - 5, y - 5, 10, 10);
                    g.setColor(SmartGradeTheme.SECONDARY_TEXT);
                    g.drawString(point.label(), x - 24, getHeight() - 12);
                    g.setColor(SmartGradeTheme.PRIMARY);
                    previousX = x;
                    previousY = y;
                }
            } finally {
                g.dispose();
            }
        }
    }
}
