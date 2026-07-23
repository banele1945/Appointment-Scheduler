package app.service;

import app.model.Appointment;
import app.model.Reminder;

import javax.swing.JOptionPane;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ReminderScheduler {
    private final SchedulerService schedulerService;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();

    public ReminderScheduler(SchedulerService schedulerService) {
        this.schedulerService = schedulerService;
    }

    public void start() {
        executor.scheduleAtFixedRate(this::tick, 5, 30, TimeUnit.SECONDS);
    }

    public void stop() {
        executor.shutdownNow();
    }

    private void tick() {
        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime soon = now.plusHours(24);
            List<Appointment> upcoming = schedulerService.listInRange(now.minusMinutes(1), soon);
            for (Appointment a : upcoming) {
                for (Reminder r : a.getReminders()) {
                    LocalDateTime trigger = a.getStartDateTime().minusMinutes(r.getMinutesBefore());
                    long deltaSec = Duration.between(now, trigger).getSeconds();
                    if (deltaSec >= 0 && deltaSec <= 30) {
                        JOptionPane.showMessageDialog(null,
                                "Reminder: " + a.getTitle() + " at " + a.getStartDateTime(),
                                "Appointment Reminder",
                                JOptionPane.INFORMATION_MESSAGE);
                    }
                }
            }
        } catch (Exception ignored) {}
    }
}


