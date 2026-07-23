package app.model;

public class Reminder {
    public enum Method { POPUP }

    private int minutesBefore; // e.g., 10 = 10 minutes before start
    private Method method;

    public Reminder(int minutesBefore, Method method) {
        if (minutesBefore < 0) throw new IllegalArgumentException("minutesBefore must be >= 0");
        this.minutesBefore = minutesBefore;
        this.method = method == null ? Method.POPUP : method;
    }

    public int getMinutesBefore() { return minutesBefore; }
    public Method getMethod() { return method; }
}


