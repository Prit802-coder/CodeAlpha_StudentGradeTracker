package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.service.AcademicService;
import com.codealpha.smartgrade.service.RankingService;
import com.codealpha.smartgrade.service.ResultQueryService;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ResultsPanel extends JPanel implements RefreshablePanel {

    private static final long serialVersionUID = 1L;

    private final AcademicService academicService;
    private final ResultQueryService resultQueryService;
    private final RankingService rankingService;

    private final JComboBox<Examination> examinationSelector =
            new JComboBox<>();

    private final JTextField searchField =
            new JTextField(20);

    private final JLabel averageLabel =
            new JLabel("Class average: N/A");

    private final JLabel studentCountLabel =
            new JLabel("Students: 0");

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new Object[]{
                            "Rank",
                            "Roll Number",
                            "Student Name",
                            "Marks Obtained",
                            "Percentage",
                            "Grade",
                            "Result"
                    }, 0) {

                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final JTable resultsTable =
            new JTable(tableModel);

    private final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(tableModel);

    public ResultsPanel(
            AcademicService academicService,
            ResultQueryService resultQueryService,
            RankingService rankingService) {

        this.academicService = academicService;
        this.resultQueryService = resultQueryService;
        this.rankingService = rankingService;

        setLayout(new BorderLayout(0, 18));
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));

        buildHeader();
        buildResultsTable();
        buildSearchListener();

        examinationSelector.addActionListener(event -> loadResults());

        refresh();
    }

    private void buildHeader() {

        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);

        JLabel title = new JLabel("Examination Results");
        title.setFont(SmartGradeTheme.HEADING_FONT);
        title.setForeground(SmartGradeTheme.TEXT);

        JLabel subtitle = new JLabel(
                "View student performance, grades and class rankings."
        );
        subtitle.setForeground(SmartGradeTheme.SECONDARY_TEXT);

        JPanel titlePanel = new JPanel(new BorderLayout(0, 5));
        titlePanel.setOpaque(false);
        titlePanel.add(title, BorderLayout.NORTH);
        titlePanel.add(subtitle, BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        controls.setOpaque(false);

        JLabel examLabel = new JLabel("Examination:");
        examLabel.setForeground(SmartGradeTheme.TEXT);

        examinationSelector.setPreferredSize(
                new java.awt.Dimension(230, 34)
        );

        searchField.setToolTipText("Search by roll number or student name");
        searchField.setPreferredSize(
                new java.awt.Dimension(220, 34)
        );

        controls.add(examLabel);
        controls.add(examinationSelector);
        controls.add(new JLabel("Search:"));
        controls.add(searchField);

        header.add(titlePanel, BorderLayout.NORTH);
        header.add(controls, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
    }

    private void buildResultsTable() {

        resultsTable.setRowSorter(sorter);
        resultsTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        SmartGradeTheme.styleTable(resultsTable);

        resultsTable.getColumnModel()
                .getColumn(0).setPreferredWidth(65);

        resultsTable.getColumnModel()
                .getColumn(1).setPreferredWidth(110);

        resultsTable.getColumnModel()
                .getColumn(2).setPreferredWidth(190);

        resultsTable.getColumnModel()
                .getColumn(3).setPreferredWidth(130);

        resultsTable.getColumnModel()
                .getColumn(4).setPreferredWidth(110);

        resultsTable.getColumnModel()
                .getColumn(5).setPreferredWidth(80);

        resultsTable.getColumnModel()
                .getColumn(6).setPreferredWidth(110);

        JScrollPane scrollPane = new JScrollPane(resultsTable);
        scrollPane.setBorder(
                BorderFactory.createLineBorder(SmartGradeTheme.BORDER)
        );

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 10));
        footer.setOpaque(false);

        studentCountLabel.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        averageLabel.setForeground(SmartGradeTheme.PRIMARY);
        averageLabel.setFont(
                SmartGradeTheme.BODY_FONT.deriveFont(Font.BOLD)
        );

        footer.add(studentCountLabel);
        footer.add(averageLabel);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(scrollPane, BorderLayout.CENTER);
        center.add(footer, BorderLayout.SOUTH);

        add(center, BorderLayout.CENTER);
    }

    private void buildSearchListener() {

        searchField.getDocument().addDocumentListener(
                new javax.swing.event.DocumentListener() {

                    @Override
                    public void insertUpdate(
                            javax.swing.event.DocumentEvent event) {
                        filterResults();
                    }

                    @Override
                    public void removeUpdate(
                            javax.swing.event.DocumentEvent event) {
                        filterResults();
                    }

                    @Override
                    public void changedUpdate(
                            javax.swing.event.DocumentEvent event) {
                        filterResults();
                    }
                }
        );
    }

    private void filterResults() {

        String query = searchField.getText().trim();

        if (query.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(
                    RowFilter.regexFilter(
                            "(?i)" + java.util.regex.Pattern.quote(query),
                            1, 2
                    )
            );
        }
    }

    private void loadResults() {

        tableModel.setRowCount(0);

        Examination examination =
                (Examination) examinationSelector.getSelectedItem();

        if (examination == null) {
            studentCountLabel.setText("Students: 0");
            averageLabel.setText("Class average: N/A");
            return;
        }

        AcademicData data = academicService.snapshot();

        List<ExamResult> results =
                resultQueryService.resultsFor(data, examination);

        List<RankingService.RankedResult> rankedResults =
                rankingService.rank(results);

        for (RankingService.RankedResult ranked : rankedResults) {

            ExamResult result = ranked.result();

            String rank = ranked.rank().isPresent()
                    ? String.valueOf(ranked.rank().getAsInt())
                    : "—";

            String marks = result.totalScore()
                    .stripTrailingZeros().toPlainString()
                    + " / "
                    + result.totalMaximum()
                    .stripTrailingZeros().toPlainString();

            String percentage = result.percentage()
                    .map(value -> value.setScale(
                            2, java.math.RoundingMode.HALF_UP
                    ) + "%")
                    .orElse("N/A");

            String grade = result.grade()
                    .map(band -> band.grade())
                    .orElse("—");

            String status = result.status().name();

            tableModel.addRow(new Object[]{
                    rank,
                    result.student().rollNumber(),
                    result.student().name(),
                    marks,
                    percentage,
                    grade,
                    status
            });
        }

        studentCountLabel.setText(
                "Students: " + results.size()
        );

        String average = resultQueryService.classAverage(results)
                .map(value -> value + "%")
                .orElse("N/A");

        averageLabel.setText("Class average: " + average);

        filterResults();
    }

    @Override
    public void refresh() {

        String previouslySelected = null;

        Examination previous =
                (Examination) examinationSelector.getSelectedItem();

        if (previous != null) {
            previouslySelected = previous.code();
        }

        AcademicData data = academicService.snapshot();

        DefaultComboBoxModel<Examination> model =
                new DefaultComboBoxModel<>();

        data.examinations().stream()
                .sorted(java.util.Comparator.comparing(Examination::date))
                .forEach(model::addElement);

        examinationSelector.setModel(model);

        examinationSelector.setRenderer(
                new javax.swing.DefaultListCellRenderer() {

                    private static final long serialVersionUID = 1L;

                    @Override
                    public java.awt.Component getListCellRendererComponent(
                            javax.swing.JList<?> list,
                            Object value,
                            int index,
                            boolean isSelected,
                            boolean cellHasFocus) {

                        super.getListCellRendererComponent(
                                list, value, index, isSelected, cellHasFocus
                        );

                        if (value instanceof Examination exam) {
                            setText(
                                    exam.name() + " (" +
                                    exam.date().format(
                                            DateTimeFormatter.ofPattern("dd MMM yyyy")
                                    ) + ")"
                            );
                        }

                        return this;
                    }
                }
        );

        if (previouslySelected != null) {
            for (int i = 0; i < model.getSize(); i++) {
                if (model.getElementAt(i).code()
                        .equals(previouslySelected)) {
                    examinationSelector.setSelectedIndex(i);
                    return;
                }
            }
        }

        if (model.getSize() > 0) {
            examinationSelector.setSelectedIndex(0);
        } else {
            loadResults();
        }
    }
}