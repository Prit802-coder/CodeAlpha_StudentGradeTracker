package com.codealpha.smartgrade.ui;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Runs file-backed service work away from Swing's Event Dispatch Thread.
 */
public final class UiTasks {
    private UiTasks() {
    }

    /**
     * Executes a task in a SwingWorker and reports failures next to the initiating screen.
     *
     * @param parent parent component for an error message
     * @param button button disabled while the task is running
     * @param task background operation
     * @param onSuccess callback run on the Event Dispatch Thread
     * @param <T> task result type
     */
    public static <T> void run(
            Component parent,
            JButton button,
            Callable<T> task,
            Consumer<T> onSuccess) {
        runTask(parent, button, task, onSuccess);
    }

    /**
     * Executes a background task without tying progress to a specific button.
     *
     * @param parent parent component for an error message
     * @param task background operation
     * @param onSuccess callback run on the Event Dispatch Thread
     * @param <T> task result type
     */
    public static <T> void run(Component parent, Callable<T> task, Consumer<T> onSuccess) {
        runTask(parent, null, task, onSuccess);
    }

    private static <T> void runTask(
            Component parent, JButton button, Callable<T> task, Consumer<T> onSuccess) {
        if (button != null) {
            button.setEnabled(false);
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                if (button != null) {
                    button.setEnabled(true);
                }
                try {
                    onSuccess.accept(get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError(parent, "The operation was interrupted. No success was reported.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    String message = cause.getMessage();
                    showError(parent, message == null || message.isBlank()
                            ? "The operation could not be completed." : message);
                }
            }
        }.execute();
    }

    private static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "SmartGrade", JOptionPane.ERROR_MESSAGE);
    }
}
