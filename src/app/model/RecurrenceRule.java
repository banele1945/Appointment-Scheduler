package app.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;

public class RecurrenceRule {
    public enum Frequency { NONE, DAILY, WEEKLY, MONTHLY }

    private Frequency frequency;
    private int interval; // every N units
    private EnumSet<DayOfWeek> byDay; // for weekly
    private Integer count; // optional
    private LocalDate until; // optional

    public RecurrenceRule(Frequency frequency, int interval, EnumSet<DayOfWeek> byDay, Integer count, LocalDate until) {
        this.frequency = frequency == null ? Frequency.NONE : frequency;
        this.interval = Math.max(1, interval);
        this.byDay = byDay == null ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(byDay);
        this.count = count;
        this.until = until;
    }

    public Frequency getFrequency() { return frequency; }
    public int getInterval() { return interval; }
    public EnumSet<DayOfWeek> getByDay() { return byDay; }
    public Integer getCount() { return count; }
    public LocalDate getUntil() { return until; }

    public boolean isActiveOn(LocalDateTime dateTime) {
        if (frequency == Frequency.NONE) return false;
        return true; // simplified; expansion logic handled in service
    }
}


