package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.service.AcademicService;
import com.codealpha.smartgrade.service.RequiredAverageCalculator;
import com.codealpha.smartgrade.service.ResultQueryService;
import com.codealpha.smartgrade.service.ResultService;
import com.codealpha.smartgrade.service.RankingService;
import com.codealpha.smartgrade.service.StatisticsService;
import com.codealpha.smartgrade.service.SubjectAnalyticsService;
import com.codealpha.smartgrade.service.TrendService;
import com.codealpha.smartgrade.service.WarningService;
import com.codealpha.smartgrade.service.WeightedResultService;
import com.codealpha.smartgrade.repository.CsvDataRepository;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.EnumMap;
import java.util.Map;

/**
 * Main SmartGrade frame with fixed sidebar navigation and a resizable work area.
 */
public final class MainWindow extends JFrame {
    private static final long serialVersionUID = 1L;
    private final AcademicService academicService;
    private final CsvDataRepository repository;
    private final ResultQueryService resultQueryService;
    private final SubjectAnalyticsService subjectAnalyticsService;
    private final WarningService warningService;
    private final JPanel contentHost = new JPanel(new CardLayout());
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSubtitle = new JLabel("Manage class records and understand academic progress.");
    private final Map<Screen, JButton> navigationButtons = new EnumMap<>(Screen.class);
    private Screen currentScreen = Screen.DASHBOARD;
    private JPanel currentPanel;

    /**
     * Creates the application shell and connects screens to saved academic data.
     *
     * @param academicService application domain service
     * @param repository CSV storage and recovery service
     */
    public MainWindow(AcademicService academicService, CsvDataRepository repository) {
        super("SmartGrade | Student Grade Management and Academic Performance Analysis");
        this.academicService = academicService;
        this.repository = repository;
        StatisticsService statisticsService = new StatisticsService();
        resultQueryService = new ResultQueryService(new ResultService(), statisticsService);
        subjectAnalyticsService = new SubjectAnalyticsService(statisticsService);
        warningService = new WarningService(resultQueryService);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 680));
        setSize(1360, 860);
        setLocationRelativeTo(null);
        setContentPane(buildApplicationLayout());
        showScreen(Screen.DASHBOARD);
    }

    /**
     * Refreshes the current screen after a saved operation.
     */
    public void refreshCurrentScreen() {
        if (currentPanel instanceof RefreshablePanel refreshable) {
            refreshable.refresh();
        }
    }

    private JPanel buildApplicationLayout() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(SmartGradeTheme.BACKGROUND);
        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(SmartGradeTheme.BACKGROUND);
        workspace.add(buildHeader(), BorderLayout.NORTH);
        workspace.add(contentHost, BorderLayout.CENTER);
        root.add(workspace, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SmartGradeTheme.WHITE);
        sidebar.setPreferredSize(new Dimension(228, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, SmartGradeTheme.BORDER));

        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setBackground(SmartGradeTheme.WHITE);
        brand.setBorder(BorderFactory.createEmptyBorder(22, 18, 22, 14));
        JLabel mark = new JLabel("S", SwingConstants.CENTER);
        mark.setOpaque(true);
        mark.setBackground(SmartGradeTheme.PRIMARY);
        mark.setForeground(Color.WHITE);
        mark.setFont(new Font("Segoe UI Semibold", Font.BOLD, 22));
        mark.setPreferredSize(new Dimension(42, 42));
        JLabel name = new JLabel("<html><b>SmartGrade</b><br><span style='color:#64748B'>Academic workspace</span></html>");
        name.setForeground(SmartGradeTheme.TEXT);
        brand.add(mark, BorderLayout.WEST);
        brand.add(name, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel navigation = new JPanel(new GridLayout(0, 1, 0, 6));
        navigation.setBackground(SmartGradeTheme.WHITE);
        navigation.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        for (Screen screen : Screen.values()) {
            JButton button = new JButton(screen.label, new LetterIcon(screen.icon));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setFocusPainted(false);
            button.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 10));
            button.addActionListener(event -> showScreen(screen));
            navigationButtons.put(screen, button);
            navigation.add(button);
        }
        sidebar.add(navigation, BorderLayout.CENTER);

        JLabel localData = new JLabel("<html><b>Local data</b><br>Saved on this computer</html>");
        localData.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        localData.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, SmartGradeTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 18, 16, 18)));
        sidebar.add(localData, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SmartGradeTheme.WHITE);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, SmartGradeTheme.BORDER));
        JPanel titleGroup = new JPanel(new GridLayout(0, 1, 0, 3));
        titleGroup.setOpaque(false);
        pageTitle.setFont(SmartGradeTheme.BODY_FONT.deriveFont(Font.BOLD, 17f));
        pageTitle.setForeground(SmartGradeTheme.TEXT);
        pageSubtitle.setForeground(SmartGradeTheme.SECONDARY_TEXT);
        titleGroup.add(pageTitle);
        titleGroup.add(pageSubtitle);
        titleGroup.setBorder(BorderFactory.createEmptyBorder(15, 24, 15, 16));
        header.add(titleGroup, BorderLayout.WEST);
        return header;
    }

    private void showScreen(Screen screen) {
        currentScreen = screen;
        navigationButtons.forEach((item, button) -> styleNavigationButton(button, item == screen));
        pageTitle.setText(screen.label);
        currentPanel = createScreen(screen);
        contentHost.removeAll();
        contentHost.add(currentPanel, CardLayoutPanel.KEY);
        ((CardLayout) contentHost.getLayout()).show(contentHost, CardLayoutPanel.KEY);
        contentHost.revalidate();
        contentHost.repaint();
    }

    private JPanel createScreen(Screen screen) {
        return switch (screen) {
            case DASHBOARD -> new DashboardPanel(academicService, resultQueryService,
                    subjectAnalyticsService, warningService, () -> showScreen(Screen.STUDENTS));
            case STUDENTS -> new StudentsPanel(academicService, resultQueryService, this::refreshCurrentScreen);
            case SUBJECTS_EXAMS -> new CatalogPanel(academicService, this::refreshCurrentScreen);
            case GRADEBOOK -> new GradebookPanel(academicService, this::refreshCurrentScreen);
            case RESULTS -> new ResultsPanel(academicService, resultQueryService, new RankingService());
            case ANALYTICS -> new AnalyticsPanel(academicService, resultQueryService, subjectAnalyticsService);
            case EARLY_WARNINGS -> new EarlyWarningsPanel(academicService, warningService);
            case REPORTS -> new ReportsPanel(academicService, resultQueryService);
            case IMPORT_HISTORY -> new ImportHistoryPanel(academicService, repository, this::refreshCurrentScreen);
            case SETTINGS -> new SettingsPanel(academicService, repository, this::refreshCurrentScreen);
        };
    }

    private void styleNavigationButton(JButton button, boolean selected) {
        button.setBackground(selected ? SmartGradeTheme.LIGHT_BLUE : SmartGradeTheme.WHITE);
        button.setForeground(selected ? SmartGradeTheme.PRIMARY : SmartGradeTheme.SECONDARY_TEXT);
        button.setFont(SmartGradeTheme.BODY_FONT.deriveFont(selected ? Font.BOLD : Font.PLAIN));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, selected ? 3 : 3, 0, 0,
                        selected ? SmartGradeTheme.PRIMARY : SmartGradeTheme.WHITE),
                BorderFactory.createEmptyBorder(10, 9, 10, 10)));
    }

    private enum Screen {
        DASHBOARD("Dashboard", "D"),
        STUDENTS("Students", "S"),
        SUBJECTS_EXAMS("Subjects & Exams", "A"),
        GRADEBOOK("Gradebook", "G"),
        RESULTS("Results", "R"),
        ANALYTICS("Analytics", "A"),
        EARLY_WARNINGS("Early Warnings", "W"),
        REPORTS("Reports", "P"),
        IMPORT_HISTORY("Import & History", "I"),
        SETTINGS("Settings", "S");

        private final String label;
        private final String icon;

        Screen(String label, String icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    private static final class CardLayoutPanel {
        private static final String KEY = "active-screen";
    }

    private static final class LetterIcon implements javax.swing.Icon {
        private final String letter;

        private LetterIcon(String letter) {
            this.letter = letter;
        }

        @Override
        public void paintIcon(java.awt.Component component, java.awt.Graphics graphics, int x, int y) {
            graphics.setColor(component.getForeground());
            graphics.setFont(SmartGradeTheme.BODY_FONT.deriveFont(Font.BOLD, 12f));
            graphics.drawString(letter, x + 5, y + 14);
        }

        @Override
        public int getIconWidth() {
            return 22;
        }

        @Override
        public int getIconHeight() {
            return 20;
        }
    }
}
