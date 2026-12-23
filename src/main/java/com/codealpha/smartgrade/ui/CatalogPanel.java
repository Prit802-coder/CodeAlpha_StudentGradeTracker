package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Subject;
import com.codealpha.smartgrade.service.AcademicService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Subject, examination and exam-subject maximum management.
 */
public final class CatalogPanel extends JPanel implements RefreshablePanel {
    private final AcademicService academicService;
    private final Runnable afterChange;
    private final DefaultTableModel subjectsModel = readOnlyModel("Code", "Subject name");
    private final DefaultTableModel examsModel = readOnlyModel("Code", "Examination", "Date", "Weight");
    private final DefaultTableModel maximaModel = readOnlyModel("Examination", "Subject", "Maximum marks");
    private final JTable subjectsTable = new JTable(subjectsModel);
    private final JTable examsTable = new JTable(examsModel);
    private final JTable maximaTable = new JTable(maximaModel);
    private final JButton editSubjectButton = new JButton("Edit");
    private final JButton deleteSubjectButton = new JButton("Delete");
    private final JButton editExamButton = new JButton("Edit");
    private final JButton deleteExamButton = new JButton("Delete");
    private final JButton editMaximumButton = new JButton("Set maximum");

    /**
     * Creates management tabs for subjects, exams, and per-subject maxima.
     *
     * @param academicService catalog operations
     * @param afterChange callback to refresh other screens
     */
    public CatalogPanel(AcademicService academicService, Runnable afterChange) {
        this.academicService = academicService;
        this.afterChange = afterChange;
        setLayout(new BorderLayout());
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 24, 24));
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Subjects", buildSubjectsTab());
        tabs.addTab("Examinations", buildExamsTab());
        tabs.addTab("Subject maximum marks", buildMaximaTab());
        add(tabs, BorderLayout.CENTER);
        refresh();
    }

    @Override
    public void refresh() {
        AcademicData data = academicService.snapshot();
        subjectsModel.setRowCount(0);
        data.subjects().stream()
                .sorted(Comparator.comparing(Subject::name, String.CASE_INSENSITIVE_ORDER))
                .forEach(subject -> subjectsModel.addRow(new Object[]{subject.code(), subject.name()}));
        examsModel.setRowCount(0);
        data.examinations().stream()
                .sorted(Comparator.comparing(Examination::date).thenComparing(Examination::code))
                .forEach(exam -> examsModel.addRow(new Object[]{
                        exam.code(), exam.name(), exam.date().toString(), exam.weightPercent().toPlainString() + "%"
                }));
        maximaModel.setRowCount(0);
        data.examSubjects().stream()
                .sorted(Comparator.comparing(ExamSubject::examCode).thenComparing(ExamSubject::subjectCode))
                .forEach(item -> maximaModel.addRow(new Object[]{
                        item.examCode(), item.subjectCode(), item.maximumMarks().toPlainString()
                }));
        updateSelectionButtons();
    }

    private JPanel buildSubjectsTab() {
        JPanel tab = new JPanel(new BorderLayout(0, 14));
        tab.setBackground(SmartGradeTheme.BACKGROUND);
        tab.add(tableToolbar("Subjects", "Add subject", this::addSubject,
                editSubjectButton, this::editSelectedSubject,
                deleteSubjectButton, this::deleteSelectedSubject), BorderLayout.NORTH);
        styleTable(subjectsTable);
        tab.add(new JScrollPane(subjectsTable), BorderLayout.CENTER);
        subjectsTable.getSelectionModel().addListSelectionListener(event -> updateSelectionButtons());
        return tab;
    }

    private JPanel buildExamsTab() {
        JPanel tab = new JPanel(new BorderLayout(0, 14));
        tab.setBackground(SmartGradeTheme.BACKGROUND);
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(tableToolbar("Examinations", "Add examination", this::addExamination,
                editExamButton, this::editSelectedExamination,
                deleteExamButton, this::deleteSelectedExamination), BorderLayout.CENTER);
        tab.add(heading, BorderLayout.NORTH);
        styleTable(examsTable);
        tab.add(new JScrollPane(examsTable), BorderLayout.CENTER);
        examsTable.getSelectionModel().addListSelectionListener(event -> updateSelectionButtons());
        return tab;
    }

    private JPanel buildMaximaTab() {
        JPanel tab = new JPanel(new BorderLayout(0, 14));
        tab.setBackground(SmartGradeTheme.BACKGROUND);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        JLabel explanation = new JLabel("Set the maximum score for every subject in each exam.");
        explanation.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        toolbar.add(explanation);
        toolbar.add(editMaximumButton);
        editMaximumButton.addActionListener(event -> editMaximum());
        tab.add(toolbar, BorderLayout.NORTH);
        styleTable(maximaTable);
        maximaTable.setAutoCreateRowSorter(true);
        maximaTable.getSelectionModel().addListSelectionListener(event -> updateSelectionButtons());
        tab.add(new JScrollPane(maximaTable), BorderLayout.CENTER);
        updateSelectionButtons();
        return tab;
    }

    private JPanel tableToolbar(
            String title,
            String addLabel,
            Runnable addAction,
            JButton editButton,
            Runnable editAction,
            JButton deleteButton,
            Runnable deleteAction) {
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(SmartGradeTheme.BODY_FONT.deriveFont(java.awt.Font.BOLD));
        toolbar.add(label, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton add = new JButton(addLabel);
        SmartGradeTheme.primaryButton(add);
        add.addActionListener(event -> addAction.run());
        editButton.addActionListener(event -> editAction.run());
        deleteButton.addActionListener(event -> deleteAction.run());
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(add);
        toolbar.add(actions, BorderLayout.EAST);
        return toolbar;
    }

    private void updateSelectionButtons() {
        editSubjectButton.setEnabled(subjectsTable.getSelectedRow() >= 0);
        deleteSubjectButton.setEnabled(subjectsTable.getSelectedRow() >= 0);
        editExamButton.setEnabled(examsTable.getSelectedRow() >= 0);
        deleteExamButton.setEnabled(examsTable.getSelectedRow() >= 0);
        editMaximumButton.setEnabled(!academicService.snapshot().subjects().isEmpty()
                && !academicService.snapshot().examinations().isEmpty());
    }

    private void addSubject() {
        showSubjectDialog(null);
    }

    private void editSelectedSubject() {
        Subject selected = selectedSubject();
        if (selected != null) {
            showSubjectDialog(selected);
        }
    }

    private void showSubjectDialog(Subject current) {
        boolean editing = current != null;
        JTextField code = new JTextField(editing ? current.code() : "");
        JTextField name = new JTextField(editing ? current.name() : "");
        code.setEditable(!editing);
        JPanel fields = fields("Subject code", code, "Subject name", name);
        int answer = JOptionPane.showConfirmDialog(this, fields,
                editing ? "Edit subject" : "Add subject",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Subject replacement = new Subject(code.getText(), name.getText());
            UiTasks.run(this, () -> {
                if (editing) {
                    academicService.updateSubject(current.code(), replacement);
                } else {
                    academicService.addSubject(replacement);
                }
                return null;
            }, ignored -> changed());
        } catch (IllegalArgumentException exception) {
            showValidationError(exception);
        }
    }

    private void deleteSelectedSubject() {
        Subject selected = selectedSubject();
        if (selected == null) {
            return;
        }
        int count = academicService.subjectMarkCount(selected.code());
        String message = "Delete subject " + selected.name() + " (" + selected.code() + ")?";
        if (count > 0) {
            message += "\nThis removes " + count + " current marks and exam maxima. "
                    + "Mark history will be retained.";
        }
        int answer = JOptionPane.showConfirmDialog(this, message, "Confirm subject deletion",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            UiTasks.run(this, deleteSubjectButton, () -> academicService.deleteSubject(selected.code()),
                    removed -> changed());
        }
    }

    private void addExamination() {
        showExaminationDialog(null);
    }

    private void editSelectedExamination() {
        Examination selected = selectedExamination();
        if (selected != null) {
            showExaminationDialog(selected);
        }
    }

    private void showExaminationDialog(Examination current) {
        boolean editing = current != null;
        JTextField code = new JTextField(editing ? current.code() : "");
        JTextField name = new JTextField(editing ? current.name() : "");
        JTextField date = new JTextField(editing ? current.date().toString() : LocalDate.now().toString());
        JTextField weight = new JTextField(editing ? current.weightPercent().toPlainString() : "0");
        code.setEditable(!editing);
        JPanel fields = fields("Exam code", code, "Exam name", name,
                "Date (YYYY-MM-DD)", date, "Weight (%)", weight);
        int answer = JOptionPane.showConfirmDialog(this, fields,
                editing ? "Edit examination" : "Add examination",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Examination replacement = new Examination(code.getText(), name.getText(),
                    LocalDate.parse(date.getText().trim()), new BigDecimal(weight.getText().trim()));
            UiTasks.run(this, () -> {
                if (editing) {
                    academicService.updateExamination(current.code(), replacement);
                } else {
                    academicService.addExamination(replacement);
                }
                return null;
            }, ignored -> changed());
        } catch (IllegalArgumentException exception) {
            showValidationError(exception);
        }
    }

    private void deleteSelectedExamination() {
        Examination selected = selectedExamination();
        if (selected == null) {
            return;
        }
        int count = academicService.examinationMarkCount(selected.code());
        String message = "Delete examination " + selected.name() + " (" + selected.code() + ")?";
        if (count > 0) {
            message += "\nThis removes " + count + " current marks and its configured maxima. "
                    + "Mark history will be retained.";
        }
        int answer = JOptionPane.showConfirmDialog(this, message, "Confirm examination deletion",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            UiTasks.run(this, deleteExamButton,
                    () -> academicService.deleteExamination(selected.code()), removed -> changed());
        }
    }

    private void editMaximum() {
        AcademicData data = academicService.snapshot();
        List<Examination> exams = data.examinations();
        List<Subject> subjects = data.subjects();
        if (exams.isEmpty() || subjects.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add at least one subject and one examination first.",
                    "Maximum marks", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JComboBox<CodeLabel<Examination>> examChoice = new JComboBox<>();
        exams.forEach(exam -> examChoice.addItem(new CodeLabel<>(exam.code(), exam.name(), exam)));
        JComboBox<CodeLabel<Subject>> subjectChoice = new JComboBox<>();
        subjects.forEach(subject -> subjectChoice.addItem(
                new CodeLabel<>(subject.code(), subject.name(), subject)));
        JTextField maximum = new JTextField();
        int selected = maximaTable.getSelectedRow();
        if (selected >= 0) {
            int modelRow = maximaTable.convertRowIndexToModel(selected);
            String examCode = maximaModel.getValueAt(modelRow, 0).toString();
            String subjectCode = maximaModel.getValueAt(modelRow, 1).toString();
            selectCode(examChoice, examCode);
            selectCode(subjectChoice, subjectCode);
            maximum.setText(maximaModel.getValueAt(modelRow, 2).toString());
        }
        JPanel fields = fields("Examination", examChoice, "Subject", subjectChoice,
                "Maximum marks", maximum);
        int answer = JOptionPane.showConfirmDialog(this, fields, "Set subject maximum",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Examination exam = ((CodeLabel<Examination>) examChoice.getSelectedItem()).value();
            Subject subject = ((CodeLabel<Subject>) subjectChoice.getSelectedItem()).value();
            ExamSubject replacement = new ExamSubject(exam.code(), subject.code(),
                    new BigDecimal(maximum.getText().trim()));
            UiTasks.run(this, editMaximumButton, () -> {
                academicService.setExamSubject(replacement);
                return null;
            }, ignored -> changed());
        } catch (IllegalArgumentException exception) {
            showValidationError(exception);
        }
    }

    private <T> void selectCode(JComboBox<CodeLabel<T>> combo, String code) {
        for (int index = 0; index < combo.getItemCount(); index++) {
            if (combo.getItemAt(index).code().equals(code)) {
                combo.setSelectedIndex(index);
                return;
            }
        }
    }

    private Subject selectedSubject() {
        int row = subjectsTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        String code = subjectsModel.getValueAt(subjectsTable.convertRowIndexToModel(row), 0).toString();
        return academicService.snapshot().subjects().stream()
                .filter(subject -> subject.code().equals(code)).findFirst().orElse(null);
    }

    private Examination selectedExamination() {
        int row = examsTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        String code = examsModel.getValueAt(examsTable.convertRowIndexToModel(row), 0).toString();
        return academicService.snapshot().examinations().stream()
                .filter(exam -> exam.code().equals(code)).findFirst().orElse(null);
    }

    private JPanel fields(Object... labelsAndFields) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10));
        for (int index = 0; index < labelsAndFields.length; index += 2) {
            panel.add(new JLabel(labelsAndFields[index].toString()));
            panel.add((java.awt.Component) labelsAndFields[index + 1]);
        }
        return panel;
    }

    private void changed() {
        refresh();
        afterChange.run();
    }

    private void showValidationError(IllegalArgumentException exception) {
        JOptionPane.showMessageDialog(this, exception.getMessage(),
                "Check the entered values", JOptionPane.WARNING_MESSAGE);
    }

    private void styleTable(JTable table) {
        table.setAutoCreateRowSorter(true);
        SmartGradeTheme.styleTable(table);
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private record CodeLabel<T>(String code, String label, T value) {
        @Override
        public String toString() {
            return code + " - " + label;
        }
    }
}
