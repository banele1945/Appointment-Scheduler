package app.ui;

import app.model.Appointment;
import app.model.RecurrenceRule;
import app.model.Reminder;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Modal dialog for creating and editing appointments, including basic
 * recurrence and reminder configuration.
 */
public class AppointmentDialog extends JDialog {
    private JTextField titleField = new JTextField();
    private JTextField dateField = new JTextField(LocalDate.now().toString()); // yyyy-MM-dd
    private JTextField startField = new JTextField("09:00"); // HH:mm
    private JTextField endField = new JTextField("10:00");
    private JTextField locationField = new JTextField();
    private JCheckBox allDayCheck = new JCheckBox("All day");
    private JTextField reminderField = new JTextField("10"); // minutes before

    private JComboBox<String> freqBox = new JComboBox<>(new String[]{"NONE","DAILY","WEEKLY","MONTHLY"});
    private JTextField intervalField = new JTextField("1");

    private Appointment result;
    private Appointment original;

    public AppointmentDialog(java.awt.Frame owner) {
        super(owner, "Appointment", true);
        build(null);
    }

    public AppointmentDialog(java.awt.Frame owner, Appointment original) {
        super(owner, "Edit Appointment", true);
        build(original);
    }

    private void build(Appointment a) {
        this.original = a;
        JPanel form = new JPanel(new GridLayout(0,2,8,8));
        form.add(new JLabel("Title")); form.add(titleField);
        form.add(new JLabel("Date (yyyy-MM-dd)")); form.add(dateField);
        form.add(new JLabel("Start (HH:mm)")); form.add(startField);
        form.add(new JLabel("End (HH:mm)")); form.add(endField);
        form.add(new JLabel("Location")); form.add(locationField);
        form.add(new JLabel("All Day")); form.add(allDayCheck);
        form.add(new JLabel("Reminder (min before)")); form.add(reminderField);
        form.add(new JLabel("Recurrence")); form.add(freqBox);
        form.add(new JLabel("Interval")); form.add(intervalField);

        JButton ok = new JButton("OK");
        JButton cancel = new JButton("Cancel");
        JPanel actions = new JPanel(); actions.add(ok); actions.add(cancel);

        getContentPane().setLayout(new BorderLayout(8,8));
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(actions, BorderLayout.SOUTH);
        setSize(420, 380);
        setLocationRelativeTo(getOwner());

        if (a != null) {
            titleField.setText(a.getTitle());
            dateField.setText(a.getStartDateTime().toLocalDate().toString());
            startField.setText(a.getStartDateTime().toLocalTime().toString());
            endField.setText(a.getEndDateTime().toLocalTime().toString());
            locationField.setText(a.getLocation());
            allDayCheck.setSelected(a.isAllDay());
            if (!a.getReminders().isEmpty()) reminderField.setText(Integer.toString(a.getReminders().get(0).getMinutesBefore()));
            if (a.getRecurrenceRule() != null) {
                freqBox.setSelectedItem(a.getRecurrenceRule().getFrequency().name());
                intervalField.setText(Integer.toString(a.getRecurrenceRule().getInterval()));
            }
        }

        ok.addActionListener(e -> {
            try {
                String title = titleField.getText().trim();
                LocalDate date = LocalDate.parse(dateField.getText().trim());
                LocalTime startTime = LocalTime.parse(startField.getText().trim());
                LocalTime endTime = LocalTime.parse(endField.getText().trim());
                LocalDateTime start = LocalDateTime.of(date, startTime);
                LocalDateTime end = LocalDateTime.of(date, endTime);
                boolean allDay = allDayCheck.isSelected();
                String location = locationField.getText().trim();

                List<Reminder> reminders = new ArrayList<>();
                int minutes = Integer.parseInt(reminderField.getText().trim());
                if (minutes >= 0) reminders.add(new Reminder(minutes, Reminder.Method.POPUP));

                RecurrenceRule rr = null;
                RecurrenceRule.Frequency freq = RecurrenceRule.Frequency.valueOf((String) freqBox.getSelectedItem());
                int interval;
                try {
                    String rawInterval = intervalField.getText() == null ? "" : intervalField.getText().trim();
                    interval = rawInterval.isEmpty() ? 1 : Integer.parseInt(rawInterval);
                    if (interval < 1) interval = 1;
                } catch (NumberFormatException nfe) {
                    interval = 1;
                }
                if (freq != RecurrenceRule.Frequency.NONE) {
                    rr = new RecurrenceRule(freq, interval, EnumSet.noneOf(java.time.DayOfWeek.class), null, null);
                }

                if (original == null) {
                    result = new Appointment(null, title, "", start, end, location, allDay, rr, reminders, null, null);
                } else {
                    result = new Appointment(original.getId(), title, original.getDescription(), start, end, location, allDay, rr, reminders, original.getCreatedAt(), original.getUpdatedAt());
                }
                dispose();
            } catch (Exception ex) {
                // simple ignore; in real app show validation errors
                dispose();
            }
        });
        cancel.addActionListener(e -> { result = null; dispose(); });
    }

    public Appointment showDialog() {
        setVisible(true);
        return result;
    }
}


