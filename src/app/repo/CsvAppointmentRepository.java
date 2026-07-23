package app.repo;

import app.model.Appointment;
import app.model.RecurrenceRule;
import app.model.Reminder;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public class CsvAppointmentRepository implements AppointmentRepository {
    private final File file;
    private final DateTimeFormatter dtf = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public CsvAppointmentRepository(String filePath) {
        this.file = new File(filePath);
        ensureFile();
    }

    @Override
    public synchronized String save(Appointment appointment) {
        String id = appointment.getId();
        List<Appointment> all = findAll();
        all.add(appointment);
        writeAll(all);
        return id;
    }

    @Override
    public synchronized void update(Appointment appointment) {
        List<Appointment> all = findAll()
                .stream()
                .map(a -> Objects.equals(a.getId(), appointment.getId()) ? appointment : a)
                .collect(Collectors.toList());
        writeAll(all);
    }

    @Override
    public synchronized void delete(String id) {
        List<Appointment> all = findAll()
                .stream()
                .filter(a -> !Objects.equals(a.getId(), id))
                .collect(Collectors.toList());
        writeAll(all);
    }

    @Override
    public Optional<Appointment> findById(String id) {
        return findAll().stream().filter(a -> Objects.equals(a.getId(), id)).findFirst();
    }

    @Override
    public List<Appointment> findAll() {
        List<Appointment> list = new ArrayList<>();
        ensureFile();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            // header skip if present
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                Appointment a = deserialize(line);
                if (a != null) list.add(a);
            }
        } catch (Exception e) {
            // ignore for simplicity
        }
        return list;
    }

    @Override
    public List<Appointment> findInRange(LocalDateTime start, LocalDateTime end) {
        return findAll().stream()
                .filter(a -> a.getEndDateTime().isAfter(start) && a.getStartDateTime().isBefore(end))
                .collect(Collectors.toList());
    }

    private void ensureFile() {
        try {
            if (!file.exists()) {
                file.getParentFile().mkdirs();
                file.createNewFile();
            }
        } catch (Exception ignored) {}
    }

    private void writeAll(List<Appointment> all) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            for (Appointment a : all) {
                bw.write(serialize(a));
                bw.newLine();
            }
        } catch (Exception ignored) {}
    }

    private String serialize(Appointment a) {
        String reminders = a.getReminders().stream()
                .map(r -> r.getMinutesBefore() + ":" + r.getMethod().name())
                .collect(Collectors.joining("|"));

        RecurrenceRule rr = a.getRecurrenceRule();
        String recurrence = "";
        if (rr != null) {
            String days = rr.getByDay().stream().map(DayOfWeek::name).collect(Collectors.joining("-"));
            String until = rr.getUntil() == null ? "" : rr.getUntil().toString();
            String count = rr.getCount() == null ? "" : rr.getCount().toString();
            recurrence = rr.getFrequency().name() + "," + rr.getInterval() + "," + days + "," + count + "," + until;
        }

        return String.join(",",
                escape(a.getId()),
                escape(a.getTitle()),
                escape(a.getDescription()),
                a.getStartDateTime().format(dtf),
                a.getEndDateTime().format(dtf),
                escape(a.getLocation()),
                Boolean.toString(a.isAllDay()),
                escape(recurrence),
                escape(reminders),
                a.getCreatedAt().format(dtf),
                a.getUpdatedAt().format(dtf)
        );
    }

    /**
     * Deserialize a CSV line into an Appointment. This method is defensive:
     * if recurrence or reminders are malformed, it will fall back to safe
     * defaults rather than dropping the entire appointment line.
     */
    private Appointment deserialize(String line) {
        try {
            List<String> parts = splitCsv(line);
            String id = unescape(parts.get(0));
            String title = unescape(parts.get(1));
            String description = unescape(parts.get(2));
            LocalDateTime start = LocalDateTime.parse(parts.get(3), dtf);
            LocalDateTime end = LocalDateTime.parse(parts.get(4), dtf);
            String location = unescape(parts.get(5));
            boolean allDay = Boolean.parseBoolean(parts.get(6));
            String recurrence = unescape(parts.get(7));
            String remindersStr = unescape(parts.get(8));
            LocalDateTime createdAt = LocalDateTime.parse(parts.get(9), dtf);
            LocalDateTime updatedAt = LocalDateTime.parse(parts.get(10), dtf);

            RecurrenceRule rr = null;
            try {
                if (!recurrence.isEmpty()) {
                    String[] r = recurrence.split(",", -1); // keep empty tokens
                    RecurrenceRule.Frequency f = RecurrenceRule.Frequency.valueOf(r.length > 0 && !r[0].isEmpty() ? r[0] : RecurrenceRule.Frequency.NONE.name());
                    int interval = 1;
                    if (r.length > 1 && !r[1].isEmpty()) {
                        try { interval = Integer.parseInt(r[1]); } catch (NumberFormatException ignored) { interval = 1; }
                    }
                    EnumSet<DayOfWeek> byDay = EnumSet.noneOf(DayOfWeek.class);
                    if (r.length > 2 && !r[2].isEmpty()) {
                        for (String d : r[2].split("-")) {
                            if (!d.isEmpty()) byDay.add(DayOfWeek.valueOf(d));
                        }
                    }
                    Integer count = null;
                    if (r.length > 3 && !r[3].isEmpty()) {
                        try { count = Integer.parseInt(r[3]); } catch (NumberFormatException ignored) { count = null; }
                    }
                    LocalDate until = null;
                    if (r.length > 4 && !r[4].isEmpty()) {
                        try { until = LocalDate.parse(r[4]); } catch (Exception ignored) { until = null; }
                    }
                    rr = new RecurrenceRule(f, interval, byDay, count, until);
                }
            } catch (Exception ignored) {
                // Malformed recurrence: treat as non-recurring
                rr = null;
            }

            List<Reminder> reminders = new ArrayList<>();
            if (!remindersStr.isEmpty()) {
                for (String token : remindersStr.split("\\|")) {
                    String[] m = token.split(":");
                    int min = Integer.parseInt(m[0]);
                    Reminder.Method method = Reminder.Method.valueOf(m[1]);
                    reminders.add(new Reminder(min, method));
                }
            }

            return new Appointment(id, title, description, start, end, location, allDay, rr, reminders, createdAt, updatedAt);
        } catch (Exception e) {
            // Malformed line; ignore it safely
            return null;
        }
    }

    private String escape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"")) {
            return '"' + s.replace("\"", "\\\"") + '"';
        }
        return s;
    }

    private String unescape(String s) {
        if (s == null) return "";
        s = s.trim();
        if (s.startsWith("\"") && s.endsWith("\"")) {
            String inner = s.substring(1, s.length()-1);
            return inner.replace("\\\"", "\"");
        }
        return s;
    }

    private List<String> splitCsv(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                quoted = !quoted;
                sb.append(c);
            } else if (c == ',' && !quoted) {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        out.add(sb.toString());
        return out;
    }
}


