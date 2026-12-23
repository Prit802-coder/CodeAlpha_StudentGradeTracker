package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.domain.AcademicData;
import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.Examination;
import com.codealpha.smartgrade.domain.Student;
import com.codealpha.smartgrade.service.AcademicService;
import com.codealpha.smartgrade.service.ResultQueryService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Student search, sorting, profile, and CRUD screen.
 */
public final class StudentsPanel extends JPanel implements RefreshablePanel {
    private final AcademicService academicService;
    private final ResultQueryService resultQueryService;
    private final Runnable afterChange;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Roll number", "Student name", "Latest percentage", "Grade", "Result"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField search = new JTextField(22);
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton profileButton = new JButton("View profile");

    /**
     * Creates the student-management table and actions.
     *
     * @param academicService student and data operations
     * @param resultQueryService latest result calculations
     * @param afterChange callback to refresh the dashboard after a save
     */
    public StudentsPanel(
            AcademicService academicService,
            ResultQueryService resultQueryService,
            Runnable afterChange) {
        this.academicService = academicService;
        this.resultQueryService = resultQueryService;
        this.afterChange = afterChange;
        setLayout(new BorderLayout(0, 16));
        setBackground(SmartGradeTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));
        add(buildToolbar(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        SmartGradeTheme.styleTable(table);
        table.getSelectionModel().addListSelectionListener(event -> updateActions());
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    showProfile(selectedStudent());
                }
            }
        });
        editButton.addActionListener(event -> editSelected());
        deleteButton.addActionListener(event -> deleteSelected());
        updateActions();
        refresh();
    }

    /**
     * Reloads visible rows from the current in-memory academic snapshot.
     */
    @Override
    public void refresh() {
        AcademicData data = academicService.snapshot();
        model.setRowCount(0);
        Optional<Examination> latestExam = data.examinations().stream()
                .max(Comparator.comparing(Examination::date).thenComparing(Examination::code));
        Map<String, ExamResult> resultsByRoll = new HashMap<>();
        latestExam.ifPresent(examination -> resultQueryService.resultsFor(data, examination)
                .forEach(result -> resultsByRoll.put(result.student().rollNumber(), result)));
        data.students().stream()
                .sorted(Comparator.comparing(Student::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Student::rollNumber))
                .forEach(student -> {
                    ExamResult result = resultsByRoll.get(student.rollNumber());
                    model.addRow(new Object[]{
                            student.rollNumber(),
                            student.name(),
                            result == null ? "N/A" : UiFormat.percentage(result.percentage()),
                            result == null ? "N/A" : result.grade().map(band -> band.grade()).orElse("—"),
                            result == null ? "No exams" : result.status().name()
                    });
                });
        updateActions();
    }

    private JPanel buildToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("Search"));
        search.setToolTipText("Find by roll number or student name");
        searchPanel.add(search);
        toolbar.add(searchPanel, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        profileButton.addActionListener(event -> {
            if (table.getSelectedRow() >= 0) {
                showProfile(selectedStudent());
            }
        });
        editButton.setToolTipText("Edit the selected student's name");
        deleteButton.setToolTipText("Delete the selected student and current marks");
        JButton addButton = new JButton("Add student");
        SmartGradeTheme.primaryButton(addButton);
        addButton.addActionListener(event -> openEditor(null));
        actions.add(profileButton);
        actions.add(editButton);
        actions.add(deleteButton);
        actions.add(addButton);
        toolbar.add(actions, BorderLayout.EAST);

        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        search.getDocument().addDocumentListener(new DocumentListener() {
            private void updateFilter() {
                String text = search.getText().trim();
                sorter.setRowFilter(text.isEmpty() ? null
                        : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text)));
            }

            @Override
            public void insertUpdate(DocumentEvent event) {
                updateFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updateFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updateFilter();
            }
        });
        return toolbar;
    }

    private void updateActions() {
        boolean selected = table.getSelectedRow() >= 0;
        editButton.setEnabled(selected);
        deleteButton.setEnabled(selected);
        profileButton.setEnabled(selected);
    }

    private Student selectedStudent() {
        int viewRow = table.getSelectedRow();
        int modelRow = table.convertRowIndexToModel(viewRow);
        String rollNumber = model.getValueAt(modelRow, 0).toString();
        return academicService.snapshot().students().stream()
                .filter(student -> student.rollNumber().equals(rollNumber))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Selected student no longer exists."));
    }

    private void editSelected() {
        if (table.getSelectedRow() >= 0) {
            openEditor(selectedStudent());
        }
    }

    private void openEditor(Student current) {
        boolean editing = current != null;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                editing ? "Edit student" : "Add student",
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(0, 16));
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBorder(BorderFactory.createEmptyBorder(20, 20, 8, 20));
        JTextField rollNumber = new JTextField(editing ? current.rollNumber() : "");
        JTextField name = new JTextField(editing ? current.name() : "");
        rollNumber.setEditable(!editing);
        form.add(new JLabel("Roll number"));
        form.add(rollNumber);
        form.add(new JLabel("Student name"));
        form.add(name);
        dialog.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel = new JButton("Cancel");
        JButton save = new JButton(editing ? "Save changes" : "Add student");
        SmartGradeTheme.primaryButton(save);
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            try {
                Student replacement = new Student(rollNumber.getText(), name.getText());
                var duplicates = academicService.possibleDuplicateNames(
                        replacement.name(), editing ? current.rollNumber() : null);
                if (!duplicates.isEmpty()) {
                    String names = duplicates.stream()
                            .map(student -> student.name() + " (" + student.rollNumber() + ")")
                            .reduce((first, second) -> first + "\n" + second).orElse("");
                    int confirm = JOptionPane.showConfirmDialog(dialog,
                            "A student with a similar name already exists:\n" + names
                                    + "\n\nContinue anyway?",
                            "Possible duplicate", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (confirm != JOptionPane.YES_OPTION) {
                        return;
                    }
                }
                UiTasks.run(this, save, () -> {
                    if (editing) {
                        academicService.updateStudent(current.rollNumber(), replacement);
                    } else {
                        academicService.addStudent(replacement);
                    }
                    return null;
                }, ignored -> {
                    dialog.dispose();
                    refresh();
                    afterChange.run();
                });
            } catch (IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(dialog, exception.getMessage(),
                        "Check student details", JOptionPane.WARNING_MESSAGE);
            }
        });
        actions.add(cancel);
        actions.add(save);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setMinimumSize(new java.awt.Dimension(420, 190));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void deleteSelected() {
        if (table.getSelectedRow() < 0) {
            return;
        }
        Student selected = selectedStudent();
        int markCount = academicService.studentMarkCount(selected.rollNumber());
        String message = "Delete " + selected.name() + " (" + selected.rollNumber() + ")?";
        if (markCount > 0) {
            message += "\nThis also removes " + markCount
                    + " current mark entries. Saved mark history will be retained.";
        }
        int confirm = JOptionPane.showConfirmDialog(this, message, "Confirm student deletion",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            UiTasks.run(this, deleteButton, () -> academicService.deleteStudent(selected.rollNumber()), removed -> {
                refresh();
                afterChange.run();
            });
        }
    }

    private void showProfile(Student student) {
        AcademicData data = academicService.snapshot();
        StringBuilder details = new StringBuilder();
        details.append(student.name()).append("\nRoll number: ").append(student.rollNumber()).append("\n\n");
        data.examinations().stream()
                .sorted(Comparator.comparing(Examination::date).thenComparing(Examination::code))
                .forEach(examination -> {
                    ExamResult result = resultQueryService.resultsFor(data, examination).stream()
                            .filter(item -> item.student().rollNumber().equals(student.rollNumber()))
                            .findFirst().orElse(null);
                    details.append(examination.name()).append(": ");
                    if (result == null || result.percentage().isEmpty()) {
                        details.append("Incomplete");
                    } else {
                        details.append(result.percentage().orElseThrow()).append("%, ")
                                .append(result.grade().orElseThrow().grade()).append(", ")
                                .append(result.status());
                    }
                    details.append("\n");
                });
        JTextArea text = new JTextArea(details.toString(), 12, 48);
        text.setEditable(false);
        text.setFont(SmartGradeTheme.BODY_FONT);
        JOptionPane.showMessageDialog(this, new JScrollPane(text),
                "Student profile", JOptionPane.INFORMATION_MESSAGE);
    }
}
