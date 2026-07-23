package app.ui;

import app.model.Appointment;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Polished calendar panel that renders day/week columns and appointment blocks
 * with modern colors and typography.
 */
public class CalendarView extends JPanel {
    private LocalDate currentDate;
    private ViewMode viewMode;
    private List<Appointment> appointments;
    
    private final int HOUR_HEIGHT = 60;
    private final int HEADER_HEIGHT = 80;
    private final int DAY_WIDTH = 150;
    
    private final Color[] APPOINTMENT_COLORS = {
        new Color(52, 152, 219),   // Blue
        new Color(46, 204, 113),   // Green
        new Color(241, 196, 15),   // Yellow
        new Color(231, 76, 60),    // Red
        new Color(155, 89, 182),   // Purple
        new Color(236, 112, 99),   // Pink
        new Color(52, 73, 94),     // Dark Blue
        new Color(22, 160, 133)    // Teal
    };
    
    public enum ViewMode { DAY, WEEK }
    
    public interface AppointmentClickListener {
        void onAppointmentClick(Appointment appointment);
        void onEmptySlotClick(LocalDate date, LocalTime time);
    }
    
    public CalendarView() {
        this.currentDate = LocalDate.now();
        this.viewMode = ViewMode.WEEK;
        this.appointments = new ArrayList<>();
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(230, 230, 230)),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
    }
    
    public void setCurrentDate(LocalDate date) {
        this.currentDate = date;
        repaint();
    }
    
    public void setViewMode(ViewMode mode) {
        this.viewMode = mode;
        repaint();
    }
    
    public void setAppointments(List<Appointment> appointments) {
        this.appointments = new ArrayList<>(appointments);
        repaint();
    }
    
    
    @Override
    public Dimension getPreferredSize() {
        if (viewMode == ViewMode.DAY) {
            return new Dimension(DAY_WIDTH + 80, HEADER_HEIGHT + (24 * HOUR_HEIGHT));
        } else {
            return new Dimension(7 * DAY_WIDTH + 80, HEADER_HEIGHT + (18 * HOUR_HEIGHT));
        }
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        if (viewMode == ViewMode.DAY) {
            drawDayView(g2d);
        } else {
            drawWeekView(g2d);
        }
    }
    
    private void drawDayView(Graphics2D g2d) {
        int y = HEADER_HEIGHT;
        LocalDate startDate = currentDate;
        
        // Draw header
        drawHeader(g2d, new LocalDate[]{startDate}, 0);
        
        // Draw time slots
        for (int hour = 0; hour < 24; hour++) {
            int yPos = y + (hour * HOUR_HEIGHT);
            drawTimeSlot(g2d, 0, yPos, DAY_WIDTH, hour);
        }
        
        // Draw appointments
        drawAppointmentsForDate(g2d, startDate, 0);
    }
    
    private void drawWeekView(Graphics2D g2d) {
        LocalDate weekStart = currentDate.minusDays((currentDate.getDayOfWeek().getValue() + 6) % 7);
        LocalDate[] days = new LocalDate[7];
        for (int i = 0; i < 7; i++) {
            days[i] = weekStart.plusDays(i);
        }
        
        // Draw headers
        drawHeader(g2d, days, 80);
        
        int y = HEADER_HEIGHT;
        int startHour = 6;
        int endHour = 22;
        
        // Draw time slots
        for (int hour = startHour; hour < endHour; hour++) {
            int yPos = y + ((hour - startHour) * HOUR_HEIGHT);
            g2d.setColor(new Color(240, 240, 240));
            g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            g2d.drawString(String.format("%02d:00", hour), 5, yPos + 15);
            
            // Horizontal line
            g2d.setColor(new Color(220, 220, 220));
            g2d.drawLine(80, yPos, 80 + (7 * DAY_WIDTH), yPos);
            
            // Vertical lines for each day
            for (int day = 0; day <= 7; day++) {
                g2d.setColor(new Color(230, 230, 230));
                g2d.drawLine(80 + (day * DAY_WIDTH), HEADER_HEIGHT, 
                            80 + (day * DAY_WIDTH), HEADER_HEIGHT + (endHour - startHour) * HOUR_HEIGHT);
            }
        }
        
        // Draw appointments
        for (int day = 0; day < 7; day++) {
            drawAppointmentsForDate(g2d, days[day], 80 + (day * DAY_WIDTH));
        }
    }
    
    private void drawHeader(Graphics2D g2d, LocalDate[] dates, int xOffset) {
        g2d.setColor(new Color(52, 152, 219));
        g2d.fillRect(xOffset, 0, dates.length * DAY_WIDTH, 40);
        
        g2d.setColor(new Color(155, 89, 182));
        g2d.fillRect(xOffset, 40, dates.length * DAY_WIDTH, 40);
        
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 14));
        
        for (int i = 0; i < dates.length; i++) {
            String dayName = dates[i].getDayOfWeek().name().substring(0, 3);
            String dateStr = dates[i].toString();
            
            g2d.drawString(dayName, xOffset + (i * DAY_WIDTH) + 10, 25);
            g2d.drawString(dateStr, xOffset + (i * DAY_WIDTH) + 10, 65);
        }
    }
    
    private void drawTimeSlot(Graphics2D g2d, int x, int y, int width, int hour) {
        g2d.setColor(new Color(240, 240, 240));
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g2d.drawString(String.format("%02d:00", hour), x + 5, y + 15);
        
        g2d.setColor(new Color(220, 220, 220));
        g2d.drawLine(80, y, width, y);
        g2d.drawLine(80, y, 80, y + HOUR_HEIGHT);
        g2d.drawLine(width, y, width, y + HOUR_HEIGHT);
    }
    
    private void drawAppointmentsForDate(Graphics2D g2d, LocalDate date, int xOffset) {
        List<Appointment> dayAppointments = new ArrayList<>();
        for (Appointment apt : appointments) {
            LocalDate aptDate = apt.getStartDateTime().toLocalDate();
            if (aptDate.equals(date)) {
                dayAppointments.add(apt);
            }
        }
        
        int startHour = 6;
        int endHour = 22;
        if (viewMode == ViewMode.DAY) {
            startHour = 0;
            endHour = 24;
        }
        
        int appointmentIndex = 0;
        for (Appointment apt : dayAppointments) {
            LocalTime startTime = apt.getStartDateTime().toLocalTime();
            LocalTime endTime = apt.getEndDateTime().toLocalTime();
            
            int startMinutes = startTime.getHour() * 60 + startTime.getMinute();
            int endMinutes = endTime.getHour() * 60 + endTime.getMinute();
            int startSlot = startMinutes / 60;
            int duration = (endMinutes - startMinutes) / 60;
            
            if (startSlot >= startHour && startSlot < endHour) {
                int yPos = HEADER_HEIGHT + ((startSlot - startHour) * HOUR_HEIGHT);
                int height = Math.max(duration * HOUR_HEIGHT, 30);
                
                Color appointmentColor = APPOINTMENT_COLORS[appointmentIndex % APPOINTMENT_COLORS.length];
                drawAppointmentBlock(g2d, xOffset, yPos, DAY_WIDTH - 10, height, apt, appointmentColor);
            }
            appointmentIndex++;
        }
    }
    
    private void drawAppointmentBlock(Graphics2D g2d, int x, int y, int width, int height, Appointment apt, Color color) {
        // Draw shadow effect
        g2d.setColor(new Color(0, 0, 0, 30));
        g2d.fillRoundRect(x + 3, y + 3, width, height, 8, 8);
        
        // Draw appointment block
        g2d.setColor(color);
        g2d.fillRoundRect(x, y, width, height, 8, 8);
        
        // Draw border
        g2d.setColor(new Color(color.getRed() - 20, color.getGreen() - 20, color.getBlue() - 20));
        g2d.drawRoundRect(x, y, width, height, 8, 8);
        
        // Draw text
        if (height >= 40) {
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));
            
            String title = apt.getTitle();
            if (title.length() > 15) title = title.substring(0, 12) + "...";
            g2d.drawString(title, x + 8, y + 20);
            
            if (height >= 60) {
                g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                String time = apt.getStartDateTime().toLocalTime().toString() + " - " + 
                             apt.getEndDateTime().toLocalTime().toString();
                g2d.drawString(time, x + 8, y + 35);
                
                if (!apt.getLocation().isEmpty() && height >= 80) {
                    String location = apt.getLocation();
                    if (location.length() > 18) location = location.substring(0, 15) + "...";
                    g2d.drawString(location, x + 8, y + 50);
                }
            }
        }
        
        // Store appointment bounds for click detection
        apt.setBounds(x, y, width, height);
    }
    
    // Helper method to convert click coordinates to appointment
    public Appointment getAppointmentAt(int x, int y) {
        for (Appointment apt : appointments) {
            if (apt.getBounds() != null) {
                Rectangle bounds = apt.getBounds();
                if (bounds.contains(x, y)) {
                    return apt;
                }
            }
        }
        return null;
    }
}
