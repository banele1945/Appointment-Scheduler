package app.service;

import app.model.Appointment;
import app.model.RecurrenceRule;
import app.repo.AppointmentRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Core domain service that manages appointment lifecycle and expansion of
 * recurring appointments for display, export, and conflict checks.
 */
public class SchedulerService {
    private final AppointmentRepository repository;

    public SchedulerService(AppointmentRepository repository) {
        this.repository = repository;
    }

    /**
     * Create a new appointment after validation and conflict detection.
     */
    public String create(Appointment appointment) {
        validate(appointment);
        if (hasConflict(appointment)) {
            throw new IllegalStateException("Appointment conflicts with existing events");
        }
        return repository.save(appointment);
    }

    /**
     * Update an existing appointment after validation and conflict detection.
     */
    public void update(Appointment appointment) {
        validate(appointment);
        if (hasConflict(appointment)) {
            throw new IllegalStateException("Appointment conflicts with existing events");
        }
        repository.update(appointment);
    }

    /** Delete an appointment by id. */
    public void delete(String id) { repository.delete(id); }

    /**
     * Find appointment by id.
     */
    public java.util.Optional<Appointment> findById(String id) {
        return repository.findById(id);
    }

    /**
     * List appointments that are visible within the given range. This expands
     * recurrence rules even when the master event's start/end fall outside the
     * requested window (so future/past occurrences still render correctly).
     */
    public List<Appointment> listInRange(LocalDateTime start, LocalDateTime end) {
        List<Appointment> all = repository.findAll();
        List<Appointment> expanded = new ArrayList<>();
        for (Appointment a : all) {
            boolean hasRecurrence = a.getRecurrenceRule() != null && a.getRecurrenceRule().getFrequency() != RecurrenceRule.Frequency.NONE;
            if (!hasRecurrence) {
                // Include non-recurring only if it overlaps the range
                if (overlap(a.getStartDateTime(), a.getEndDateTime(), start, end)) {
                    expanded.add(a);
                }
            } else {
                expanded.addAll(expandRecurrence(a, start, end));
            }
        }
        return expanded;
    }

    private void validate(Appointment a) {
        Objects.requireNonNull(a.getTitle());
        if (!a.getEndDateTime().isAfter(a.getStartDateTime())) {
            throw new IllegalArgumentException("End must be after start");
        }
    }

    public boolean hasConflict(Appointment candidate) {
        LocalDateTime windowStart = candidate.getStartDateTime().minusHours(12);
        LocalDateTime windowEnd = candidate.getEndDateTime().plusHours(12);
        for (Appointment existing : repository.findInRange(windowStart, windowEnd)) {
            if (!existing.getId().equals(candidate.getId())) {
                if (overlap(existing.getStartDateTime(), existing.getEndDateTime(), candidate.getStartDateTime(), candidate.getEndDateTime())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean overlap(LocalDateTime s1, LocalDateTime e1, LocalDateTime s2, LocalDateTime e2) {
        return e1.isAfter(s2) && e2.isAfter(s1);
    }

    /**
     * Expand a recurring appointment into concrete occurrences within the
     * provided range. The returned appointments are copies suitable for
     * rendering and export (ids are suffixed for uniqueness).
     */
    private List<Appointment> expandRecurrence(Appointment master, LocalDateTime rangeStart, LocalDateTime rangeEnd) {
        RecurrenceRule rr = master.getRecurrenceRule();
        List<Appointment> out = new ArrayList<>();
        if (rr == null || rr.getFrequency() == RecurrenceRule.Frequency.NONE) return out;

        LocalDateTime occurrenceStart = master.getStartDateTime();
        LocalDateTime occurrenceEnd = master.getEndDateTime();
        int count = 0;
        while (occurrenceStart.isBefore(rangeEnd)) {
            boolean withinUntil = rr.getUntil() == null || !occurrenceStart.toLocalDate().isAfter(rr.getUntil());
            if (!withinUntil) break;

            boolean include = !occurrenceEnd.isBefore(rangeStart) && !occurrenceStart.isAfter(rangeEnd);
            if (include) {
                Appointment copy = new Appointment(
                        master.getId() + ":" + occurrenceStart.toString(),
                        master.getTitle(),
                        master.getDescription(),
                        occurrenceStart,
                        occurrenceEnd,
                        master.getLocation(),
                        master.isAllDay(),
                        master.getRecurrenceRule(),
                        master.getReminders(),
                        master.getCreatedAt(),
                        master.getUpdatedAt()
                );
                out.add(copy);
            }

            count++;
            if (rr.getCount() != null && count >= rr.getCount()) break;

            switch (rr.getFrequency()) {
                case DAILY:
                    occurrenceStart = occurrenceStart.plusDays(rr.getInterval());
                    occurrenceEnd = occurrenceEnd.plusDays(rr.getInterval());
                    break;
                case WEEKLY:
                    // If specific days provided, step to next matching day
                    if (!rr.getByDay().isEmpty()) {
                        LocalDate nextDate = nextWeeklyDate(occurrenceStart.toLocalDate(), rr.getByDay(), rr.getInterval());
                        LocalTime startTime = occurrenceStart.toLocalTime();
                        LocalTime endTime = occurrenceEnd.toLocalTime();
                        occurrenceStart = LocalDateTime.of(nextDate, startTime);
                        occurrenceEnd = LocalDateTime.of(nextDate, endTime);
                    } else {
                        occurrenceStart = occurrenceStart.plusWeeks(rr.getInterval());
                        occurrenceEnd = occurrenceEnd.plusWeeks(rr.getInterval());
                    }
                    break;
                case MONTHLY:
                    occurrenceStart = occurrenceStart.plusMonths(rr.getInterval());
                    occurrenceEnd = occurrenceEnd.plusMonths(rr.getInterval());
                    break;
                default:
                    return out;
            }
        }
        return out;
    }

    /**
     * Compute the next date matching any of the provided days of week,
     * honoring the interval in weeks.
     */
    private LocalDate nextWeeklyDate(LocalDate currentDate, java.util.Set<DayOfWeek> days, int intervalWeeks) {
        // find next day in set; if passed through a week, jump interval weeks ahead
        for (int i = 1; i <= 7 * intervalWeeks + 7; i++) {
            LocalDate candidate = currentDate.plusDays(i);
            if (days.contains(candidate.getDayOfWeek())) return candidate;
        }
        return currentDate.plusWeeks(intervalWeeks);
    }
}


