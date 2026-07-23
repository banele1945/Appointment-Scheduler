package app.ui;

import app.model.Appointment;
import app.service.IcsService;
import app.service.ReminderScheduler;
import app.service.SchedulerService;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JComboBox;
import javax.swing.KeyStroke;
import javax.swing.JLabel;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.SwingConstants;
import javax.swing.JTabbedPane;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Color;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Main application window: orchestrates views (calendar, cards, table),
 * provides toolbar/menu actions, and keeps UI state in sync with the
 * underlying scheduler service.
 */
public class MainFrame extends JFrame {
    private final SchedulerService schedulerService;
    @SuppressWarnings("unused")
    private final ReminderScheduler reminderScheduler;
    private final IcsService icsService;

    private final DefaultTableModel tableModel = new DefaultTableModel(new Object[]{"Start","End","Title"}, 0);
    private final JTable table = new JTable(tableModel);
    private final CardListView cardListView = new CardListView();
    private final DayGridPanel dayGridPanel = new DayGridPanel();
    private final CalendarView calendarView = new CalendarView();
    private final JTabbedPane tabbedPane = new JTabbedPane();
    
    private LocalDate currentDate = LocalDate.now();
    private ViewMode viewMode = ViewMode.DAY;
    private final JComboBox<String> viewSelector = new JComboBox<>(new String[]{"Day","Week","Month"});
    private final JTextField searchField = new JTextField(20);
    private final JTextField quickAddField = new JTextField(25);
    private final JButton quickAddButton = new JButton("Add");
    private final JLabel statusBar = new JLabel(" Ready ");
    private Timer statusTimer;
    private java.util.List<Appointment> displayed = new java.util.ArrayList<>();

    private enum ViewMode { DAY, WEEK, MONTH }

    public MainFrame(SchedulerService schedulerService, ReminderScheduler reminderScheduler, IcsService icsService) {
        super("Appointment Scheduler");
        this.schedulerService = schedulerService;
        this.reminderScheduler = reminderScheduler;
        this.icsService = icsService;

        setSize(1200, 750);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setLayout(new BorderLayout());
        add(buildNorth(), BorderLayout.NORTH);
        
        // Create tabbed pane with all views - Beautiful modern UI
        tabbedPane.addTab("📅 Calendar View", buildCalendarPanel());
        tabbedPane.addTab("🎨 Card View", new JScrollPane(cardListView));
        tabbedPane.addTab("📋 Table View", new JScrollPane(table));
        add(tabbedPane, BorderLayout.CENTER);
        
        add(buildStatusBar(), BorderLayout.SOUTH);
        setJMenuBar(buildMenu());

        installShortcuts();
        refreshView();
    }

    private JPanel buildNorth() {
        JPanel container = new JPanel(new BorderLayout());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton prev = new JButton("< Prev");
        JButton today = new JButton("Today");
        JButton next = new JButton("Next >");
        JButton add = new JButton("New");
        JButton edit = new JButton("Edit");
        JButton del = new JButton("Delete");

        viewSelector.addActionListener(e -> {
            String sel = (String) viewSelector.getSelectedItem();
            viewMode = "Week".equals(sel) ? ViewMode.WEEK : ("Month".equals(sel) ? ViewMode.MONTH : ViewMode.DAY);
            refreshView();
        });

        prev.addActionListener(e -> { shiftRange(-1); refreshView(); });
        today.addActionListener(e -> { currentDate = LocalDate.now(); refreshView(); });
        next.addActionListener(e -> { shiftRange(1); refreshView(); });
        add.addActionListener(e -> onNew());
        edit.addActionListener(e -> onEdit());
        del.addActionListener(e -> onDelete());

        toolbar.add(prev); toolbar.add(today); toolbar.add(next);
        toolbar.add(viewSelector);
        toolbar.add(add); toolbar.add(edit); toolbar.add(del);

        JPanel searchQuick = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        searchField.setToolTipText("Search title");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshView(); }
            public void removeUpdate(DocumentEvent e) { refreshView(); }
            public void changedUpdate(DocumentEvent e) { refreshView(); }
        });
        quickAddField.setToolTipText("Quick add: Title @ HH:mm-HH:mm");
        quickAddButton.addActionListener(e -> onQuickAdd());
        searchQuick.add(new JLabel("Search:"));
        searchQuick.add(searchField);
        searchQuick.add(new JLabel(" Quick Add:"));
        searchQuick.add(quickAddField);
        searchQuick.add(quickAddButton);

        container.add(toolbar, BorderLayout.WEST);
        container.add(searchQuick, BorderLayout.EAST);
        return container;
    }

    private JPanel buildStatusBar() {
        JPanel p = new JPanel(new BorderLayout());
        statusBar.setHorizontalAlignment(SwingConstants.LEFT);
        p.add(statusBar, BorderLayout.CENTER);
        return p;
    }

    private JMenuBar buildMenu() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");
        JMenuItem importIcs = new JMenuItem("Import .ics");
        JMenuItem exportIcs = new JMenuItem("Export .ics");
        JMenuItem syncGoogle = new JMenuItem("Sync to Google Calendar");
        importIcs.addActionListener(e -> doImport());
        exportIcs.addActionListener(e -> doExport());
        syncGoogle.addActionListener(e -> doGoogleSync());
        file.add(importIcs); file.add(exportIcs); file.addSeparator(); file.add(syncGoogle);
        bar.add(file);

        JMenu view = new JMenu("View");
        JMenuItem day = new JMenuItem("Day");
        JMenuItem week = new JMenuItem("Week");
        JMenuItem month = new JMenuItem("Month");
        day.addActionListener(e -> { viewSelector.setSelectedItem("Day"); });
        week.addActionListener(e -> { viewSelector.setSelectedItem("Week"); });
        month.addActionListener(e -> { viewSelector.setSelectedItem("Month"); });
        view.add(day); view.add(week); view.add(month);
        bar.add(view);
        return bar;
    }

    private void refreshView() {
        tableModel.setRowCount(0);
        LocalDateTime[] range = computeRange();
        List<Appointment> list = schedulerService.listInRange(range[0], range[1]);
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        displayed = list.stream()
                .filter(a -> query.isEmpty() || a.getTitle().toLowerCase().contains(query))
                .sorted((a,b) -> a.getStartDateTime().compareTo(b.getStartDateTime()))
                .collect(java.util.stream.Collectors.toList());
        for (Appointment a : displayed) {
            tableModel.addRow(new Object[]{a.getStartDateTime(), a.getEndDateTime(), a.getTitle()});
        }

        // Update calendar view
        calendarView.setCurrentDate(currentDate);
        calendarView.setViewMode(viewMode == ViewMode.DAY ? CalendarView.ViewMode.DAY : CalendarView.ViewMode.WEEK);
        calendarView.setAppointments(displayed);
        calendarView.repaint();
        
        // Update card list view
        cardListView.setAppointments(displayed);
        
        // Update day grid view
        dayGridPanel.setDate(currentDate);
        dayGridPanel.setAppointments(displayed);
        dayGridPanel.repaint();

        String titleSuffix;
        switch (viewMode) {
            case WEEK:
                titleSuffix = range[0].toLocalDate() + " - " + range[1].toLocalDate();
                break;
            case MONTH:
                titleSuffix = range[0].toLocalDate().getMonth() + " " + range[0].getYear();
                break;
            default:
                titleSuffix = currentDate.toString();
        }
        setTitle("Appointment Scheduler - " + titleSuffix);
        statusBar.setText(" Showing " + tableModel.getRowCount() + " of " + list.size() + " appointments ");
        statusBar.setForeground(java.awt.Color.DARK_GRAY);
    }

    private void onNew() {
        AppointmentDialog dlg = new AppointmentDialog(this);
        Appointment a = dlg.showDialog();
        if (a != null) {
            try {
                schedulerService.create(a);
                refreshView();
                showStatus("Appointment created successfully", new java.awt.Color(0,128,0));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                showStatus("Failed to create appointment: " + ex.getMessage(), java.awt.Color.RED);
            }
        }
    }

    private void onEdit() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        Appointment selected = displayed.size() > row ? displayed.get(row) : null;
        if (selected == null) return;
        Appointment target = resolveMaster(selected);
        if (target == null) return;

        AppointmentDialog dlg = new AppointmentDialog(this, target);
        Appointment updated = dlg.showDialog();
        if (updated != null) {
            try {
                schedulerService.update(updated);
                refreshView();
                showStatus("Appointment updated", new java.awt.Color(0,128,0));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                showStatus("Failed to update: " + ex.getMessage(), java.awt.Color.RED);
            }
        }
    }

    private void onDelete() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        Appointment selected = displayed.size() > row ? displayed.get(row) : null;
        if (selected == null) return;
        Appointment target = resolveMaster(selected);
        if (target == null) return;
        int confirm = JOptionPane.showConfirmDialog(this, "Delete selected appointment?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            schedulerService.delete(target.getId());
            refreshView();
            showStatus("Appointment deleted", new java.awt.Color(0,128,0));
        }
    }

    /**
     * Resolve the persisted master appointment for a possibly expanded
     * occurrence. For non-recurring appointments, returns the same instance.
     */
    private Appointment resolveMaster(Appointment selected) {
        String id = selected.getId();
        if (id != null && id.contains(":")) {
            String masterId = id.substring(0, id.indexOf(':'));
            // Directly resolve via service to avoid scanning expanded occurrences
            return schedulerService.findById(masterId).orElse(null);
        }
        return selected;
    }

    private void doImport() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            try {
                List<Appointment> list = icsService.importIcs(f);
                for (Appointment a : list) schedulerService.create(a);
                refreshView();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void doExport() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            try {
                LocalDateTime[] range = computeRange();
                List<Appointment> list = schedulerService.listInRange(range[0], range[1]);
                icsService.exportIcs(f, list);
                JOptionPane.showMessageDialog(this, "Exported to " + f.getAbsolutePath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void shiftRange(int delta) {
        switch (viewMode) {
            case WEEK:
                currentDate = currentDate.plusWeeks(delta);
                break;
            case MONTH:
                currentDate = currentDate.plusMonths(delta);
                break;
            default:
                currentDate = currentDate.plusDays(delta);
        }
    }

    private LocalDateTime[] computeRange() {
        LocalDateTime start;
        LocalDateTime end;
        switch (viewMode) {
            case WEEK: {
                LocalDate weekStart = currentDate.minusDays((currentDate.getDayOfWeek().getValue() + 6) % 7);
                start = weekStart.atStartOfDay();
                end = weekStart.plusDays(6).atTime(LocalTime.MAX);
                break;
            }
            case MONTH: {
                LocalDate first = currentDate.withDayOfMonth(1);
                LocalDate last = first.plusMonths(1).minusDays(1);
                start = first.atStartOfDay();
                end = last.atTime(LocalTime.MAX);
                break;
            }
            default:
                start = currentDate.atStartOfDay();
                end = currentDate.atTime(LocalTime.MAX);
        }
        return new LocalDateTime[]{start, end};
    }

    private void onQuickAdd() {
        String text = quickAddField.getText();
        if (text == null || text.trim().isEmpty()) return;
        try {
            String[] parts = text.split("@");
            String title = parts[0].trim();
            LocalTime startT; LocalTime endT;
            if (parts.length > 1) {
                String[] times = parts[1].trim().split("-");
                startT = LocalTime.parse(times[0].trim());
                endT = LocalTime.parse(times[1].trim());
            } else {
                startT = LocalTime.now().withSecond(0).withNano(0);
                endT = startT.plusHours(1);
            }
            LocalDate date = currentDate;
            Appointment a = new Appointment(title, LocalDateTime.of(date, startT), LocalDateTime.of(date, endT));
            schedulerService.create(a);
            quickAddField.setText("");
            refreshView();
            showStatus("Appointment created successfully", new java.awt.Color(0,128,0));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Quick add format: Title @ HH:mm-HH:mm", "Error", JOptionPane.ERROR_MESSAGE);
            showStatus("Failed to create appointment: " + ex.getMessage(), java.awt.Color.RED);
        }
    }

    private void installShortcuts() {
        table.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "edit");
        table.getActionMap().put("edit", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { onEdit(); }
        });
        table.getInputMap().put(KeyStroke.getKeyStroke("DELETE"), "delete");
        table.getActionMap().put("delete", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { onDelete(); }
        });
        getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("control N"), "new");
        getRootPane().getActionMap().put("new", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { onNew(); }
        });
        getRootPane().getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F5"), "refresh");
        getRootPane().getActionMap().put("refresh", new javax.swing.AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { refreshView(); }
        });
    }

    private void showStatus(String message, java.awt.Color color) {
        statusBar.setText(" " + message + " ");
        statusBar.setForeground(color);
        if (statusTimer != null && statusTimer.isRunning()) statusTimer.stop();
        statusTimer = new javax.swing.Timer(4000, e -> {
            statusBar.setText(" Ready ");
            statusBar.setForeground(java.awt.Color.DARK_GRAY);
        });
        statusTimer.setRepeats(false);
        statusTimer.start();
    }

    private void doGoogleSync() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export to Google Calendar (.ics file)");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("iCalendar Files", "ics"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            if (!f.getName().endsWith(".ics")) f = new File(f.getAbsolutePath() + ".ics");
            try {
                LocalDateTime[] range = computeRange();
                List<Appointment> list = schedulerService.listInRange(range[0], range[1]);
                icsService.exportIcs(f, list);
                JOptionPane.showMessageDialog(this,
                    "Appointments exported successfully!\n\nTo sync with Google Calendar:\n" +
                    "1. Go to Google Calendar (calendar.google.com)\n" +
                    "2. Click Settings > Import & export\n" +
                    "3. Select the .ics file and import\n\n" +
                    "File location: " + f.getAbsolutePath(),
                    "Google Calendar Sync", JOptionPane.INFORMATION_MESSAGE);
                showStatus("Exported to Google Calendar format", new java.awt.Color(0,128,0));
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                showStatus("Failed to export: " + ex.getMessage(), java.awt.Color.RED);
            }
        }
    }
    
    private JPanel buildCalendarPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        
        // Add mouse listener for appointment clicks
        calendarView.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Appointment clicked = calendarView.getAppointmentAt(e.getX(), e.getY());
                if (clicked != null) {
                    table.getSelectionModel().clearSelection();
                    // Find and select in displayed list
                    for (int i = 0; i < displayed.size(); i++) {
                        if (displayed.get(i).getId().equals(clicked.getId())) {
                            table.getSelectionModel().setSelectionInterval(i, i);
                            break;
                        }
                    }
                }
            }
        });
        
        JScrollPane scrollPane = new JScrollPane(calendarView);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }
}