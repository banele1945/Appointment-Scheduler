package app.ui;

import app.model.Appointment;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Scrollable;

/** Grid-style day view showing appointments as colored blocks on a time line */
public class DayGridPanel extends JPanel implements Scrollable {
    private static final int HOUR_HEIGHT = 60; // pixels per hour
    private static final int START_HOUR = 6;
    private static final int END_HOUR = 23;
    private LocalDate date;
    private List<Appointment> appointments = new ArrayList<>();
    @SuppressWarnings("unused")
    private Runnable onAppointmentClick;
    @SuppressWarnings("unused")
    private int selectedSlot = -1;

    public DayGridPanel() {
        setPreferredSize(new Dimension(0, (END_HOUR - START_HOUR) * HOUR_HEIGHT));
        setOpaque(true);
        setBackground(Color.WHITE);
    }

    public void setDate(LocalDate date) { this.date = date; }

    public void setAppointments(List<Appointment> appointments) {
        this.appointments = new ArrayList<>(appointments);
        repaint();
    }

    public void setOnAppointmentClick(Runnable r) { this.onAppointmentClick = r; }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

        int width = getWidth();

        // draw hour lines and labels
        for (int hour = START_HOUR; hour < END_HOUR; hour++) {
            int y = (hour - START_HOUR) * HOUR_HEIGHT;
            g2d.setColor(Color.GRAY);
            g2d.drawLine(60, y, width, y);
            String time = String.format("%02d:00", hour);
            g2d.setColor(Color.DARK_GRAY);
            g2d.drawString(time, 5, y + 15);
        }

        // draw appointments
        int apptIndex = 0;
        for (Appointment apt : appointments) {
            if (!date.equals(apt.getStartDateTime().toLocalDate())) continue;
            LocalTime start = apt.getStartDateTime().toLocalTime();
            LocalTime end = apt.getEndDateTime().toLocalTime();
            int startY = (start.getHour() - START_HOUR) * HOUR_HEIGHT + (start.getMinute() * HOUR_HEIGHT) / 60;
            int endY = (end.getHour() - START_HOUR) * HOUR_HEIGHT + (end.getMinute() * HOUR_HEIGHT) / 60;
            int height = endY - startY;
            int x = 80 + (apptIndex % 3) * ((width - 90) / 3);
            int w = (width - 90) / 3;

            // nice color gradient
            Color bg = getColorForIndex(apptIndex);
            g2d.setColor(bg);
            g2d.fillRoundRect(x, startY, w, Math.max(height, 20), 8, 8);

            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            String title = apt.getTitle();
            if (title.length() > 20) title = title.substring(0, 20) + "...";
            g2d.drawString(title, x + 5, startY + 15);
            g2d.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            g2d.drawString(start + " - " + end, x + 5, startY + 28);

            apptIndex++;
        }
    }

    private Color getColorForIndex(int idx) {
        Color[] colors = {
            new Color(70, 130, 180),
            new Color(219, 112, 147),
            new Color(60, 179, 113),
            new Color(255, 165, 0),
            new Color(147, 112, 219)
        };
        return colors[idx % colors.length];
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 20; }
    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return 200; }
    @Override
    public boolean getScrollableTracksViewportWidth() { return true; }
    @Override
    public boolean getScrollableTracksViewportHeight() { return false; }
}

