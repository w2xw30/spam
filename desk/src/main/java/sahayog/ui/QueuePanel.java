package sahayog.ui;

import sahayog.config.AppConfig;
import sahayog.db.IncidentRepository;
import sahayog.model.Incident;
import sahayog.model.Status;
import sahayog.model.User;
import sahayog.service.CsvExporter;
import sahayog.service.TriageQueue;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The triage queue: open incidents, most important first. Double-click a row to open it. */
public class QueuePanel extends JPanel {
    private static final String[] COLUMNS = {"#", "Ref", "Urgency", "Needs", "Place", "People", "Trust", "Status", "Age", "Message"};

    private final User user;
    private final IncidentRepository incidents = new IncidentRepository();
    private final TriageQueue queue = new TriageQueue();
    private final List<Incident> shown = new ArrayList<>();

    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All open", "New", "Verified", "Assigned", "On the way"});
    private final JLabel info = Ui.muted(" ");

    public QueuePanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(0, 10));
        Ui.pad(this, 16);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton refresh = new JButton("Refresh");
        JButton export = new JButton("Export CSV");
        top.add(Ui.bold("Show"));
        top.add(statusFilter);
        top.add(refresh);
        top.add(export);
        top.add(info);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new Ui.ColourRenderer());
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);   // the message column gets the spare space
        int[] widths = {36, 100, 76, 130, 190, 58, 50, 84, 50, 360};
        for (int k = 0; k < widths.length; k++) {
            table.getColumnModel().getColumn(k).setPreferredWidth(widths[k]);
        }
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Ui.LINE));

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(Ui.muted("Order: urgency, then type of need (rescue > medical > food > shelter), trust, people and reports."),
                BorderLayout.SOUTH);

        refresh.addActionListener(e -> reload());
        statusFilter.addActionListener(e -> reload());
        export.addActionListener(e -> exportCsv());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    Incident selected = shown.get(table.getSelectedRow());
                    new IncidentDialog(SwingUtilities.getWindowAncestor(QueuePanel.this), selected.getId(), user, QueuePanel.this::reload)
                            .setVisible(true);
                }
            }
        });

        reload();
        int seconds = Math.max(10, AppConfig.getInt("queue.refresh"));
        new Timer(seconds * 1000, e -> reload()).start();   // refresh the queue automatically
    }

    public void reload() {
        try {
            queue.load(incidents.findAll());
            String filter = (String) statusFilter.getSelectedItem();
            Map<Status, Integer> countByStatus = new HashMap<>();
            shown.clear();
            model.setRowCount(0);
            int rank = 1;
            for (Incident i : queue.inOrder()) {
                countByStatus.merge(i.getStatus(), 1, Integer::sum);
                if (!filter.equals("All open") && !i.getStatus().label().equals(filter)) {
                    continue;
                }
                shown.add(i);
                model.addRow(new Object[]{rank++, i.getReference(), i.getUrgency(), i.getNeedsText(), i.getPlaceText(),
                        i.getPeopleCount() > 0 ? i.getPeopleCount() : "", i.getTrustScore(), i.getStatus(),
                        age(i.getCreatedAt()), i.getSummary()});
            }
            info.setText(shown.size() + " shown · " + countByStatus.getOrDefault(Status.NEW, 0) + " waiting to be checked · updated "
                    + LocalDateTime.now().toLocalTime().withNano(0));
        } catch (SQLException e) {
            info.setText("Cannot load incidents: " + e.getMessage());
        }
    }

    /** Saves the rows on screen to a CSV file. */
    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("sahayog-queue.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        String[] header = {"Ref", "Urgency", "Needs", "Place", "People", "Trust", "Status", "Message"};
        String[][] rows = new String[shown.size()][];
        for (int r = 0; r < shown.size(); r++) {
            Incident i = shown.get(r);
            rows[r] = new String[]{i.getReference(), i.getUrgency().label(), i.getNeedsText(), i.getPlaceText(),
                    String.valueOf(i.getPeopleCount()), String.valueOf(i.getTrustScore()), i.getStatus().label(), i.getSummary()};
        }
        try {
            new CsvExporter().export(header, rows, chooser.getSelectedFile());
            Ui.info(this, rows.length + " incidents saved to " + chooser.getSelectedFile().getName());
        } catch (IOException e) {
            Ui.error(this, "Could not save the file: " + e.getMessage());
        }
    }

    static String age(LocalDateTime time) {
        Duration d = Duration.between(time, LocalDateTime.now());
        if (d.toMinutes() < 60) return d.toMinutes() + " min";
        if (d.toHours() < 24) return d.toHours() + " h";
        return d.toDays() + " d";
    }
}
