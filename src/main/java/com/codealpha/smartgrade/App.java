package com.codealpha.smartgrade;

import com.codealpha.smartgrade.repository.CsvDataRepository;
import com.codealpha.smartgrade.service.AcademicService;
import com.codealpha.smartgrade.ui.MainWindow;

import javax.swing.SwingUtilities;
import java.nio.file.Path;

/**
 * Starts the SmartGrade desktop application.
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            Path dataDirectory = Path.of(
                    System.getProperty("user.home"),
                    ".smartgrade",
                    "data"
            );

            CsvDataRepository repository =
                    new CsvDataRepository(dataDirectory);

            AcademicService academicService =
                    new AcademicService(repository);

            MainWindow window =
                    new MainWindow(academicService, repository);

            window.setVisible(true);
        });
    }
}