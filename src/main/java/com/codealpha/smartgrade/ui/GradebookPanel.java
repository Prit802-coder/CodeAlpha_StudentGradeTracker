package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamSubject;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Mark;
import com.codealpha.smartgrade.domain.MarkChangeSource;
import com.codealpha.smartgrade.domain.MarkKey;
import com.codealpha.smartgrade.domain.MarkStatus;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.domain.Subject;
import com.codealpha.smartgrade.service.AcademicService;

import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Spreadsheet-style, keyboard-friendly mark entry with one bulk save.
 */
public final class GradebookPanel extends JPanel implements RefreshablePanel, NavigationGuard {
    private final AcademicService academicService;
    private final Runnable afterChange;
    private final JComboBox<Choice<Examination>> examinations = new JComboBox<>();
    private final JComboBox<Choice<Subject>> subjects = new JComboBox<>();
    private final JLabel maximumLabel = new JLabel("Select an examination and subject.");
    private final JLabel stateLabel = new JLabel("No unsaved changes");
    private final JButton saveButton = new JButton("Save marks");
    private final MarkTableModel model = new MarkTableModel();
    private final JTable table = new JTable(model);
    private String selectedExamCode;
    private String selectedSubjectCode;
    private boolean loading;

    /**
     * Creates a bulk-entry gradebook for all students in each selected subject.
     *
     * @param academicService validated mark operations
     * @param afterChange callback to update other visible summaries
     */
    public GradebookPanel(AcademicService academicService, Runnable afterChange) {
        this.academicService = academicService;
        this.afterChange = afterChange;
        setLayout(new BorderLayout(0, 14));
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 24, 24));
        add(buildControls(), BorderLayout.NORTH);
        table.setAutoCreateRowSorter(true);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        SmartGradeTheme.styleTable(table);
        JComboBox<MarkStatus> statusEditor = new JComboBox<>(MarkStatus.values());
        table.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(statusEditor));
        table.getModel().addTableModelListener(event -> {
            if (!loading && event.getType() == javax.swing.event.TableModelEvent.UPDATE) {
                stateLabel.setText("Unsaved mark changes");
                stateLabel.setForeground(SmartGradeTheme.WARNING);
            }
        });
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    @Override
    public void refresh() {
        AcademicData data = academicService.snapshot();
        loading = true;
        examinations.removeAllItems();
        data.examinations().stream()
                .sorted(Comparator.comparing(Examination::date).thenComparing(Examination::code))
                .forEach(exam -> examinations.addItem(new Choice<>(exam.code(), exam.name(), exam)));
        subjects.removeAllItems();
        data.subjects().stream()
                .sorted(Comparator.comparing(Subject::name, String.CASE_INSENSITIVE_ORDER))
                .forEach(subject -> subjects.addItem(new Choice<>(subject.code(), subject.name(), subject)));
        selectChoice(examinations, selectedExamCode);
        selectChoice(subjects, selectedSubjectCode);
        if (examinations.getSelectedItem() == null && examinations.getItemCount() > 0) {
            examinations.setSelectedIndex(examinations.getItemCount() - 1);
        }
        if (subjects.getSelectedItem() == null && subjects.getItemCount() > 0) {
            subjects.setSelectedIndex(0);
        }
        selectedExamCode = selectedCode(examinations);
        selectedSubjectCode = selectedCode(subjects);
        loading = false;
        loadRows();
    }

    @Override
    public boolean canLeave() {
        if (!model.isDirty()) {
            return true;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Discard the unsaved mark changes?",
                "Unsaved marks", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
    }

    private JPanel buildControls() {
        JPanel controls = new JPanel(new BorderLayout(10, 10));
        controls.setOpaque(false);
        JPanel selectors = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        selectors.setOpaque(false);
        selectors.add(new JLabel("Examination"));
        examinations.setPreferredSize(new java.awt.Dimension(220, 34));
        selectors.add(examinations);
        selectors.add(new JLabel("Subject"));
        subjects.setPreferredSize(new java.awt.Dimension(220, 34));
        selectors.add(subjects);
        selectors.add(maximumLabel);
        controls.add(selectors, BorderLayout.NORTH);

        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        stateLabel.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        actions.add(stateLabel, BorderLayout.WEST);
        SmartGradeTheme.primaryButton(saveButton);
        saveButton.addActionListener(event -> saveMarks());
        actions.add(saveButton, BorderLayout.EAST);
        controls.add(actions, BorderLayout.SOUTH);

        examinations.addActionListener(event -> selectionChanged());
        subjects.addActionListener(event -> selectionChanged());
        return controls;
    }

    private void selectionChanged() {
        if (loading) {
            return;
        }
        String newExam = selectedCode(examinations);
        String newSubject = selectedCode(subjects);
        if (model.isDirty()) {
            int answer = JOptionPane.showConfirmDialog(this,
                    "Discard the unsaved mark changes before changing selection?",
                    "Unsaved marks", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                loading = true;
                selectChoice(examinations, selectedExamCode);
                selectChoice(subjects, selectedSubjectCode);
                loading = false;
                return;
            }
        }
        selectedExamCode = newExam;
        selectedSubjectCode = newSubject;
        loadRows();
    }

    private void loadRows() {
        AcademicData data = academicService.snapshot();
        model.setDirty(false);
        model.setRowCount(0);
        if (selectedExamCode == null || selectedSubjectCode == null) {
            maximumLabel.setText("Add an examination and subject to enter marks.");
            stateLabel.setText("No unsaved changes");
            return;
        }
        ExamSubject examSubject = data.examSubjects().stream()
                .filter(item -> item.examCode().equals(selectedExamCode)
                        && item.subjectCode().equals(selectedSubjectCode))
                .findFirst().orElse(null);
        maximumLabel.setText(examSubject == null
                ? "Maximum marks not configured"
                : "Maximum: " + examSubject.maximumMarks().toPlainString());
        data.students().stream()
                .sorted(Comparator.comparing(Student::name, String.CASE_INSENSITIVE_ORDER))
                .forEach(student -> {
                    Mark mark = examSubject == null ? Mark.notEntered() : academicService.markFor(
                            new MarkKey(student.rollNumber(), selectedExamCode, selectedSubjectCode));
                    model.addRow(new Object[]{
                            student.rollNumber(),
                            student.name(),
                            mark.status(),
                            mark.score() == null ? "" : mark.score().toPlainString()
                    });
                });
        model.setDirty(false);
        stateLabel.setText(data.students().isEmpty()
                ? "Add students before entering marks." : "No unsaved changes");
        saveButton.setEnabled(examSubject != null && !data.students().isEmpty());
    }

    private void saveMarks() {
        if (!table.isEditing() || table.getCellEditor().stopCellEditing()) {
            Map<MarkKey, Mark> replacements = new LinkedHashMap<>();
            try {
                for (int row = 0; row < model.getRowCount(); row++) {
                    String rollNumber = model.getValueAt(row, 0).toString();
                    MarkStatus status = (MarkStatus) model.getValueAt(row, 2);
                    String scoreText = model.getValueAt(row, 3).toString().trim();
                    Mark mark;
                    if (status == MarkStatus.SCORED) {
                        if (scoreText.isEmpty()) {
                            throw new IllegalArgumentException(
                                    "Enter a score for " + model.getValueAt(row, 1) + " or change the status.");
                        }
                        mark = Mark.scored(new BigDecimal(scoreText));
                    } else if (status == MarkStatus.ABSENT) {
                        mark = Mark.absent();
                    } else {
                        mark = Mark.notEntered();
                    }
                    replacements.put(new MarkKey(rollNumber, selectedExamCode, selectedSubjectCode), mark);
                }
            } catch (NumberFormatException exception) {
                JOptionPane.showMessageDialog(this, "Scores must be valid numbers with at most two decimals.",
                        "Invalid score", JOptionPane.WARNING_MESSAGE);
                return;
            } catch (IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage(),
                        "Invalid mark entry", JOptionPane.WARNING_MESSAGE);
                return;
            }

            UiTasks.run(this, saveButton,
                    () -> academicService.setMarks(replacements, MarkChangeSource.MANUAL), changed -> {
                        model.setDirty(false);
                        stateLabel.setText(changed + " mark change(s) saved");
                        stateLabel.setForeground(SmartGradeTheme.SUCCESS);
                        loadRows();
                        afterChange.run();
                    });
        }
    }

    private String selectedCode(JComboBox<? extends Choice<?>> combo) {
        Object selected = combo.getSelectedItem();
        return selected instanceof Choice<?> choice ? choice.code() : null;
    }

    private <T> void selectChoice(JComboBox<Choice<T>> combo, String code) {
        if (code == null) {
            return;
        }
        for (int index = 0; index < combo.getItemCount(); index++) {
            if (combo.getItemAt(index).code().equals(code)) {
                combo.setSelectedIndex(index);
                return;
            }
        }
    }

    private record Choice<T>(String code, String label, T value) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final class MarkTableModel extends DefaultTableModel {
        private boolean dirty;

        private MarkTableModel() {
            super(new Object[]{"Roll number", "Student", "Status", "Score"}, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 2 || column == 3;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 2 ? MarkStatus.class : String.class;
        }

        @Override
        public void setValueAt(Object value, int row, int column) {
            super.setValueAt(value, row, column);
            dirty = true;
        }

        private boolean isDirty() {
            return dirty;
        }

        private void setDirty(boolean dirty) {
            this.dirty = dirty;
        }
    }
}
