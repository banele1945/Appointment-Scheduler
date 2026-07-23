package app.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.awt.Rectangle;

public class Appointment {
    private final String id;
    private String title;
    private String description;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private String location;
    private boolean allDay;
    private RecurrenceRule recurrenceRule; // nullable
    private final List<Reminder> reminders;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Rectangle bounds; // For UI rendering only, not persisted

    public Appointment(String id,
                       String title,
                       String description,
                       LocalDateTime startDateTime,
                       LocalDateTime endDateTime,
                       String location,
                       boolean allDay,
                       RecurrenceRule recurrenceRule,
                       List<Reminder> reminders,
                       LocalDateTime createdAt,
                       LocalDateTime updatedAt) {
        this.id = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
        this.title = Objects.requireNonNull(title, "title");
        this.description = description == null ? "" : description;
        this.startDateTime = Objects.requireNonNull(startDateTime, "startDateTime");
        this.endDateTime = Objects.requireNonNull(endDateTime, "endDateTime");
        if (!endDateTime.isAfter(startDateTime)) {
            throw new IllegalArgumentException("End must be after start");
        }
        this.location = location == null ? "" : location;
        this.allDay = allDay;
        this.recurrenceRule = recurrenceRule; // may be null
        this.reminders = reminders == null ? new ArrayList<>() : new ArrayList<>(reminders);
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
        this.updatedAt = updatedAt == null ? this.createdAt : updatedAt;
    }

    public Appointment(String title, LocalDateTime startDateTime, LocalDateTime endDateTime) {
        this(null, title, "", startDateTime, endDateTime, "", false, null, new ArrayList<>(), null, null);
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = Objects.requireNonNull(title); touch(); }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description == null ? "" : description; touch(); }
    public LocalDateTime getStartDateTime() { return startDateTime; }
    public void setStartDateTime(LocalDateTime startDateTime) {
        if (startDateTime == null) throw new IllegalArgumentException("startDateTime null");
        if (!endDateTime.isAfter(startDateTime)) throw new IllegalArgumentException("End must be after start");
        this.startDateTime = startDateTime; touch();
    }
    public LocalDateTime getEndDateTime() { return endDateTime; }
    public void setEndDateTime(LocalDateTime endDateTime) {
        if (endDateTime == null) throw new IllegalArgumentException("endDateTime null");
        if (!endDateTime.isAfter(startDateTime)) throw new IllegalArgumentException("End must be after start");
        this.endDateTime = endDateTime; touch();
    }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location == null ? "" : location; touch(); }
    public boolean isAllDay() { return allDay; }
    public void setAllDay(boolean allDay) { this.allDay = allDay; touch(); }
    public RecurrenceRule getRecurrenceRule() { return recurrenceRule; }
    public void setRecurrenceRule(RecurrenceRule recurrenceRule) { this.recurrenceRule = recurrenceRule; touch(); }
    public List<Reminder> getReminders() { return new ArrayList<>(reminders); }
    public void setReminders(List<Reminder> newReminders) { this.reminders.clear(); if (newReminders != null) this.reminders.addAll(newReminders); touch(); }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public Rectangle getBounds() { return bounds; }
    public void setBounds(int x, int y, int width, int height) { this.bounds = new Rectangle(x, y, width, height); }

    private void touch() { this.updatedAt = LocalDateTime.now(); }
}


