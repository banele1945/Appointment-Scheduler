package app;

import app.repo.CsvAppointmentRepository;
import app.repo.AppointmentRepository;
import app.service.IcsService;
import app.service.ReminderScheduler;
import app.service.SchedulerService;
import app.ui.MainFrame;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        // Initialize repository and services
        AppointmentRepository repository = new CsvAppointmentRepository("appointments.csv");
        SchedulerService schedulerService = new SchedulerService(repository);
        ReminderScheduler reminderScheduler = new ReminderScheduler(schedulerService);
        IcsService icsService = new IcsService(schedulerService);

        // Start UI on Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(schedulerService, reminderScheduler, icsService);
            frame.setVisible(true);
        });

        // Start reminder checks after UI is up
        reminderScheduler.start();
    }
}


