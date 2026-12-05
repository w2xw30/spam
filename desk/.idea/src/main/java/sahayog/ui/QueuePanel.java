package sahayog.ui;

import sahayog.config.AppConfig;
import sahayog.db.IncidentRepository;
import sahayog.db.SupplyRepository;
import sahayog.model.Incident;
import sahayog.model.Status;
import sahayog.model.Supply;
import sahayog.model.User;
import sahayog.service.TriageQueue;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** The triage queue: open incidents, most important first. Double-click opens the incident. */
public class QueuePanel extends JPanel {
    private static final String[] COLUMNS = {"#", "Ref", "Urgency", "Needs", "Place", "People", "Trust", "Reports", "Status", "Age", "Message"};

    private final User user;
    private final IncidentRepository incidents = new IncidentRepository();
    private final SupplyRepository supplies = new SupplyRepository();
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
    private final JLabel stockAlert = new JLabel(" ");

    public QueuePanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(0, 10));
        Ui.pad(this, 16);

        JPanel top = new JPanel(new BorderLayout());
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.add(Ui.bold("Show"));
        left.add(statusFilter);
        JButton refresh = new JButton("Refresh");
        left.add(refresh);
        left.add(info);
        top.add(left, BorderLayout.WEST);
        stockAlert.setForeground(Ui.CRITICAL);
        top.add(stockAlert, BorderLayout.EAST);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new Ui.ColourRenderer());
        table.setFillsViewportHeight(true);
        // fixed widths for the short columns, the message column gets the rest
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        int[] widths = {36, 100, 76, 130, 190, 58, 50, 62, 84, 50, 380};
        for (int k = 0; k < widths.length; k++) {
            table.getColumnModel().getColumn(k).setPreferredWidth(widths[k]);
            if (k < widths.length - 1) table.getColumnModel().getColumn(k).setMinWidth(widths[k]);
        }
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Ui.LINE));

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(Ui.muted("Order: urgency, then type of need (rescue > medical > food > shelter), trust, people and number of reports. Double-click a row to open it."),
                BorderLayout.SOUTH);

        refresh.addActionListener(e -> reload());
        statusFilter.addActionListener(e -> reload());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    openSelected();
                }
            }
        });

        reload();
        int seconds = Math.max(10, AppConfig.getInt("queue.refresh"));
        new Timer(seconds * 1000, e -> reload()).start();
    }

    public void reload() {
        try {
            queue.load(incidents.findAll());
            String filter = (String) statusFilter.getSelectedItem();
            shown.clear();
            model.setRowCount(0);
            int rank = 1;
            for (Incident i : queue.inOrder()) {
                if (!"All open".equals(filter) && !i.getStatus().label().equals(filter)) continue;
                shown.add(i);
                model.addRow(new Object[]{rank++, i.getReference(), i.getUrgency(), i.getNeedsText(), i.getPlaceText(),
                        i.getPeopleCount() > 0 ? i.getPeopleCount() : "", new Ui.TrustValue(i.getTrustScore()),
                        i.getReportCount(), i.getStatus(), age(i.getCreatedAt()), i.getSummary()});
            }
            long waiting = shown.stream().filter(i -> i.getStatus() == Status.NEW).count();
            info.setText(shown.size() + " shown · " + waiting + " waiting to be checked · updated " + LocalDateTime.now().toLocalTime().withNano(0));
            checkStock();
        } catch (SQLException e) {
            info.setText("Cannot load incidents: " + e.getMessage());
        }
    }

    private void checkStock() throws SQLException {
        List<String> low = new ArrayList<>();
        for (Supply s : supplies.findAll()) {
            if (s.isLow()) low.add(s.getItemName() + " (" + s.getStock() + ")");
        }
        stockAlert.setText(low.isEmpty() ? " " : "Low stock: " + String.join(", ", low));
    }

    private void openSelected() {
        Incident selected = shown.get(table.getSelectedRow());
        new IncidentDialog(javax.swing.SwingUtilities.getWindowAncestor(this), selected.getId(), user, this::reload).setVisible(true);
    }

    static String age(LocalDateTime time) {
        Duration d = Duration.between(time, LocalDateTime.now());
        if (d.toMinutes() < 60) return d.toMinutes() + " min";
        if (d.toHours() < 24) return d.toHours() + " h";
        return d.toDays() + " d";
    }
}
