package app.service;

import app.model.Appointment;
import app.model.RecurrenceRule;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class IcsService {
    @SuppressWarnings("unused")
    private final SchedulerService schedulerService;

    public IcsService(SchedulerService schedulerService) {
        this.schedulerService = schedulerService;
    }

    public void exportIcs(File file, List<Appointment> events) throws Exception {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("BEGIN:VCALENDAR\n");
            bw.write("VERSION:2.0\n");
            for (Appointment a : events) {
                bw.write("BEGIN:VEVENT\n");
                bw.write("UID:" + a.getId() + "\n");
                bw.write("SUMMARY:" + escapeIcsText(a.getTitle()) + "\n");
                
                // Add description if present
                if (a.getDescription() != null && !a.getDescription().isEmpty()) {
                    bw.write("DESCRIPTION:" + escapeIcsText(a.getDescription()) + "\n");
                }
                
                // Add location if present
                if (a.getLocation() != null && !a.getLocation().isEmpty()) {
                    bw.write("LOCATION:" + escapeIcsText(a.getLocation()) + "\n");
                }
                
                bw.write("DTSTART:" + toIcs(a.getStartDateTime()) + "\n");
                bw.write("DTEND:" + toIcs(a.getEndDateTime()) + "\n");
                
                // Add recurrence rule if present
                if (a.getRecurrenceRule() != null && a.getRecurrenceRule().getFrequency() != RecurrenceRule.Frequency.NONE) {
                    bw.write("RRULE:" + toRRule(a.getRecurrenceRule()) + "\n");
                }
                
                // Add creation and modification timestamps
                bw.write("CREATED:" + toIcs(a.getCreatedAt()) + "\n");
                bw.write("LAST-MODIFIED:" + toIcs(a.getUpdatedAt()) + "\n");
                
                bw.write("END:VEVENT\n");
            }
            bw.write("END:VCALENDAR\n");
        }
    }

    public List<Appointment> importIcs(File file) throws Exception {
        // Enhanced parser: handles SUMMARY, DESCRIPTION, LOCATION, DTSTART, DTEND
        List<Appointment> list = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            String summary = null, description = null, location = null;
            LocalDateTime start = null, end = null;
            
            while ((line = br.readLine()) != null) {
                if (line.startsWith("BEGIN:VEVENT")) {
                    summary = description = location = null; start = end = null;
                } else if (line.startsWith("SUMMARY:")) {
                    summary = unescapeIcsText(line.substring("SUMMARY:".length()));
                } else if (line.startsWith("DESCRIPTION:")) {
                    description = unescapeIcsText(line.substring("DESCRIPTION:".length()));
                } else if (line.startsWith("LOCATION:")) {
                    location = unescapeIcsText(line.substring("LOCATION:".length()));
                } else if (line.startsWith("DTSTART:")) {
                    start = fromIcs(line.substring("DTSTART:".length()));
                } else if (line.startsWith("DTEND:")) {
                    end = fromIcs(line.substring("DTEND:".length()));
                } else if (line.startsWith("END:VEVENT")) {
                    if (summary != null && start != null && end != null) {
                        // Use the full constructor with all parameters
                        Appointment apt = new Appointment(
                            null,  // id - will be auto-generated
                            summary,  // title
                            description != null ? description : "",  // description
                            start,  // startDateTime
                            end,  // endDateTime
                            location != null ? location : "",  // location
                            false,  // allDay
                            null,  // recurrenceRule
                            new java.util.ArrayList<>(),  // reminders
                            null,  // createdAt - will be auto-generated
                            null   // updatedAt - will be auto-generated
                        );
                        list.add(apt);
                    }
                }
            }
        }
        return list;
    }
    
    private String unescapeIcsText(String text) {
        if (text == null) return "";
        return text.replace("\\n", "\n")
                   .replace("\\,", ",")
                   .replace("\\;", ";")
                   .replace("\\\\", "\\");
    }

    private String toIcs(LocalDateTime dt) {
        return dt.format(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"));
    }

    private LocalDateTime fromIcs(String s) {
        return LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"));
    }
    
    private String escapeIcsText(String text) {
        if (text == null) return "";
        // Escape special characters in ICS format
        return text.replace("\\", "\\\\")
                   .replace(",", "\\,")
                   .replace(";", "\\;")
                   .replace("\n", "\\n");
    }

    private String toRRule(RecurrenceRule rr) {
        StringBuilder sb = new StringBuilder();
        sb.append("FREQ=").append(rr.getFrequency().name());
        sb.append(";INTERVAL=").append(rr.getInterval());
        if (!rr.getByDay().isEmpty()) {
            sb.append(";BYDAY=");
            boolean first = true;
            for (java.time.DayOfWeek d : rr.getByDay()) {
                if (!first) sb.append(","); first = false;
                sb.append(toIcsDay(d));
            }
        }
        if (rr.getCount() != null) sb.append(";COUNT=").append(rr.getCount());
        if (rr.getUntil() != null) sb.append(";UNTIL=").append(rr.getUntil().toString().replaceAll("-", ""));
        return sb.toString();
    }

    private String toIcsDay(java.time.DayOfWeek d) {
        switch (d) {
            case MONDAY: return "MO";
            case TUESDAY: return "TU";
            case WEDNESDAY: return "WE";
            case THURSDAY: return "TH";
            case FRIDAY: return "FR";
            case SATURDAY: return "SA";
            case SUNDAY: return "SU";
            default: return "MO";
        }
    }
}


