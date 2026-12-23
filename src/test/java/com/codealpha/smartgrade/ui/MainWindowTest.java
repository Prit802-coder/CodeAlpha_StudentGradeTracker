package com.codealpha.smartgrade.ui;

import com.codealpha.smartgrade.repository.CsvDataRepository;
import com.codealpha.smartgrade.service.AcademicService;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MainWindowTest {

    @TempDir
    Path tempDirectory;

    @Test
    void createsSmartGradeDesktopWindow() throws Exception {

        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());

        CsvDataRepository repository =
                new CsvDataRepository(tempDirectory);

        AcademicService academicService =
                new AcademicService(repository);

        SwingUtilities.invokeAndWait(() -> {

            MainWindow window =
                    new MainWindow(academicService, repository);

            try {

                assertAll(

                        () -> assertEquals(
                                "SmartGrade | Student Grade Management and Academic Performance Analysis",
                                window.getTitle()
                        ),

                        () -> assertEquals(
                                JFrame.EXIT_ON_CLOSE,
                                window.getDefaultCloseOperation()
                        ),

                        () -> assertEquals(
                                new Dimension(1080, 680),
                                window.getMinimumSize()
                        ),

                        () -> assertEquals(
                                new Dimension(1360, 860),
                                window.getSize()
                        ),

                        () -> assertEquals(
                                2,
                                window.getContentPane().getComponentCount()
                        ),

                        () -> assertTrue(window.isResizable()),

                        () -> assertTrue(window.isVisible() == false)
                );

            } finally {

                window.dispose();

            }
        });
    }
}