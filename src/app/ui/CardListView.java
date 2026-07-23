package app.ui;

import app.model.Appointment;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JPanel;

/** Card-style list view showing appointments as beautiful colored cards */
/**
 * Simple card-based list view for appointments. Each appointment is rendered
 * as a colored card with key details.
 */
public class CardListView extends JPanel {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private List<Appointment> appointments = new ArrayList<>();

    public CardListView() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(new Color(245, 245, 250));
    }

    public void setAppointments(List<Appointment> appointments) {
        this.appointments = new ArrayList<>(appointments);
        removeAll();
        for (Appointment apt : appointments) {
            add(new AppointmentCard(apt));
        }
        revalidate();
        repaint();
    }

    private class AppointmentCard extends JPanel {
        private final Appointment apt;

        public AppointmentCard(Appointment apt) {
            this.apt = apt;
            setPreferredSize(new Dimension(0, 90));
            setOpaque(true);
            setBackground(getColorForIndex(appointments.indexOf(apt)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();

            // draw colored background
            g2d.setColor(getBackground());
            g2d.fillRoundRect(10, 5, width - 20, height - 10, 12, 12);

            // draw shadow
            g2d.setColor(new Color(0, 0, 0, 30));
            g2d.fillRoundRect(12, 7, width - 20, height - 10, 12, 12);

            // reset to colored background
            g2d.setColor(getBackground());
            g2d.fillRoundRect(10, 5, width - 20, height - 10, 12, 12);

            // draw title
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            g2d.drawString(apt.getTitle(), 25, 30);

            // draw time
            g2d.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            String time = apt.getStartDateTime().format(TIME_FMT) + " - " + apt.getEndDateTime().format(TIME_FMT);
            g2d.drawString(time, 25, 50);

            // draw location if exists
            if (apt.getLocation() != null && !apt.getLocation().isEmpty()) {
                g2d.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 11));
                g2d.setColor(new Color(255, 255, 255, 200));
                g2d.drawString("📍 " + apt.getLocation(), 25, 70);
            }
        }

        private Color getColorForIndex(int idx) {
            Color[] colors = {
                new Color(70, 130, 180),
                new Color(219, 112, 147),
                new Color(60, 179, 113),
                new Color(255, 165, 0),
                new Color(147, 112, 219),
                new Color(255, 140, 0),
                new Color(32, 178, 170)
            };
            return colors[idx % colors.length];
        }
    }
}

