package sahayog.ui;

import sahayog.db.IncidentRepository;
import sahayog.db.SupplyRepository;
import sahayog.db.TeamRepository;
import sahayog.db.UserRepository;
import sahayog.exceptions.AlreadyAssignedException;
import sahayog.exceptions.InsufficientStockException;
import sahayog.exceptions.InvalidStatusException;
import sahayog.model.HelpRequest;
import sahayog.model.Incident;
import sahayog.model.MessageInfo;
import sahayog.model.Status;
import sahayog.model.StatusChange;
import sahayog.model.Supply;
import sahayog.model.Team;
import sahayog.model.User;
import sahayog.service.AssignmentService;
import sahayog.service.InventoryService;
import sahayog.service.TrustService;
import sahayog.strategy.AssignmentStrategy;
import sahayog.strategy.GeoUtils;
import sahayog.strategy.LeastBusyStrategy;
import sahayog.strategy.NearestTeamStrategy;
import sahayog.strategy.SkillMatchStrategy;
import sahayog.trust.SignalResult;
import sahayog.trust.TrustScorer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Separate window for one incident: details, messages, status, team, supplies and trust. */
public class IncidentDialog extends JDialog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("d MMM, HH:mm");

    private final int incidentId;
    private final User user;
    private final Runnable onChange;

    private final IncidentRepository incidents = new IncidentRepository();
    private final TeamRepository teamRepo = new TeamRepository();
    private final SupplyRepository supplyRepo = new SupplyRepository();
    private final UserRepository users = new UserRepository();
    private final AssignmentService assignments = new AssignmentService();
    private final InventoryService inventory = new InventoryService();
    private final TrustService trust = new TrustService(incidents, TrustScorer.withAllSignals());

    private Incident incident;

    public IncidentDialog(Window owner, int incidentId, User user, Runnable onChange) {
        super(owner, "Incident", ModalityType.MODELESS);
        this.incidentId = incidentId;
        this.user = user;
        this.onChange = onChange;
        setSize(1060, 700);
        setLocationRelativeTo(owner);
        rebuild();
    }

    /** Loads the incident again and redraws everything (after any change). */
    private void rebuild() {
        try {
            incident = incidents.findById(incidentId).orElse(null);
            if (incident == null) {
                Ui.error(this, "This incident no longer exists.");
                dispose();
                return;
            }
            setTitle(incident.getReference() + " · Sahayog");

            JPanel header = new JPanel(new BorderLayout());
            header.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Ui.LINE), BorderFactory.createEmptyBorder(14, 18, 12, 18)));
            header.add(Ui.title(incident.getReference() + "   " + incident.getStatus().label()), BorderLayout.NORTH);
            header.add(Ui.muted(Ui.label(incident.getCategory()) + " · received " + incident.getCreatedAt().format(TIME)
                    + " · priority score " + incident.priorityScore()), BorderLayout.SOUTH);

            JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scroll(buildLeft()), scroll(buildRight()));
            split.setResizeWeight(0.58);
            split.setBorder(null);

            getContentPane().removeAll();
            getContentPane().setLayout(new BorderLayout());
            getContentPane().add(header, BorderLayout.NORTH);
            getContentPane().add(split, BorderLayout.CENTER);
            revalidate();
            repaint();
        } catch (SQLException e) {
            Ui.error(this, "Database error: " + e.getMessage());
        }
    }

    private JScrollPane scroll(JComponent c) {
        JScrollPane s = new JScrollPane(c);
        s.setBorder(null);
        s.getVerticalScrollBar().setUnitIncrement(16);
        s.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return s;
    }

    // ---------------- left: details, messages, history ----------------

    private JPanel buildLeft() throws SQLException {
        JPanel p = column();

        JPanel facts = new JPanel(new GridBagLayout());
        facts.setAlignmentX(LEFT_ALIGNMENT);
        int row = 0;
        JLabel urgency = Ui.bold(incident.getUrgency().label());
        urgency.setForeground(Ui.urgencyColour(incident.getUrgency()));
        addFact(facts, row++, "Urgency", urgency);
        addFact(facts, row++, "Needs", new JLabel(incident.getNeedsText()));
        addFact(facts, row++, "Place", new JLabel(incident.getPlaceText()));
        addFact(facts, row++, "People", new JLabel(incident.getPeopleCount() > 0 ? String.valueOf(incident.getPeopleCount()) : "Not mentioned"));
        addFact(facts, row++, "Reports", new JLabel(incident.getReportCount() + (incident.getReportCount() > 1 ? " (duplicates merged)" : "")));
        JLabel trustLabel = Ui.bold(String.valueOf(incident.getTrustScore()));
        trustLabel.setForeground(Ui.trustColour(incident.getTrustScore()));
        addFact(facts, row, "Trust", trustLabel);
        facts.setMaximumSize(new Dimension(Integer.MAX_VALUE, facts.getPreferredSize().height));
        p.add(facts);

        p.add(section("Messages"));
        for (MessageInfo m : incidents.findMessages(incidentId)) {
            p.add(left(wrapped(m.getText(), 420)));
            String meta = Ui.label(m.getChannel()) + " · " + m.getReceivedAt().format(TIME)
                    + (m.getContact().isEmpty() ? "" : " · " + m.getContact())
                    + (m.getPredicted() != null ? " · AI: " + Ui.label(m.getPredicted()) + " (" + Math.round(m.getConfidence() * 100) + "%)" : "");
            p.add(left(Ui.muted(meta)));
            p.add(Box.createVerticalStrut(12));
        }

        p.add(section("History"));
        for (StatusChange h : incident.getHistory()) {
            String line = h.getChangedAt().format(TIME) + "   " + Ui.label(h.getTo())
                    + (h.getChangedBy() != null ? " · " + h.getChangedBy() : "")
                    + (h.getNote() != null ? " · " + h.getNote() : "");
            p.add(left(wrapped(line, 420)));
            p.add(Box.createVerticalStrut(4));
        }
        p.add(Box.createVerticalGlue());
        return p;
    }

    private void addFact(JPanel panel, int row, String name, JComponent value) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = row;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(3, 0, 3, 18);
        g.gridx = 0;
        panel.add(Ui.muted(name), g);
        g.gridx = 1;
        g.weightx = 1;
        panel.add(value, g);
    }

    // ---------------- right: actions ----------------

    private JPanel buildRight() throws SQLException {
        JPanel p = column();
        p.setBackground(Ui.SOFT);

        if (user.canManage()) {
            buildStatusSection(p);
            if (incident.getStatus() == Status.VERIFIED) {
                buildAssignSection(p);
            }
            if (incident.getStatus() == Status.VERIFIED || incident.getStatus() == Status.ASSIGNED
                    || incident.getStatus() == Status.ON_THE_WAY) {
                buildSupplySection(p);
            }
        } else {
            p.add(left(Ui.muted("Operators can view incidents. A coordinator verifies and assigns them.")));
        }
        buildTrustSection(p);
        p.add(Box.createVerticalGlue());
        return p;
    }

    private void buildStatusSection(JPanel p) {
        p.add(section("Status"));
        List<Status> next = incident.getStatus().allowedNext();
        if (next.isEmpty()) {
            p.add(left(Ui.muted("Resolved. No more changes.")));
            return;
        }
        JTextField note = new JTextField();
        note.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        note.setAlignmentX(LEFT_ALIGNMENT);
        note.putClientProperty("JTextField.placeholderText", "Note (optional)");
        p.add(note);
        p.add(Box.createVerticalStrut(8));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        for (Status s : next) {
            if (s == Status.ASSIGNED) continue;   // use the team section below
            String text = s == Status.FAKE ? "Mark fake" : s == Status.NEW ? "Reopen" : s.label();
            JButton b = new JButton(text);
            if (s == Status.FAKE) b.setForeground(Ui.CRITICAL);
            b.addActionListener(e -> changeStatus(s, note.getText()));
            buttons.add(b);
            buttons.add(Box.createHorizontalStrut(6));
        }
        p.add(buttons);
    }

    private void changeStatus(Status to, String note) {
        try {
            incidents.updateStatus(incident, to, user.getId(), note);
            users.logAction(user.getId(), "status_" + to.toDb(), "incident", incidentId);
            if (to == Status.VERIFIED || to == Status.FAKE) {
                trust.recalculate(incidentId);
            }
            onChange.run();
            rebuild();
        } catch (InvalidStatusException e) {
            Ui.error(this, e.getMessage());
            rebuild();
        } catch (SQLException e) {
            Ui.error(this, "Database error: " + e.getMessage());
        }
    }

    private void buildAssignSection(JPanel p) throws SQLException {
        p.add(section("Assign a team"));
        List<Team> teams = teamRepo.findAll();
        AssignmentStrategy[] strategies = {new SkillMatchStrategy(), new NearestTeamStrategy(), new LeastBusyStrategy()};

        JComboBox<AssignmentStrategy> strategyBox = new JComboBox<>(strategies);
        strategyBox.setRenderer((list, value, index, selected, focus) -> new JLabel(" " + value.getName()));
        JComboBox<Team> teamBox = new JComboBox<>(teams.toArray(new Team[0]));
        JSpinner eta = new JSpinner(new SpinnerNumberModel(45, 5, 1440, 5));
        JLabel why = Ui.muted(" ");
        JButton suggest = new JButton("Suggest");
        JButton assign = new JButton("Assign team");

        JPanel row1 = flowRow();
        row1.add(strategyBox);
        row1.add(suggest);
        p.add(row1);
        p.add(Box.createVerticalStrut(6));
        JPanel row2 = flowRow();
        row2.add(teamBox);
        row2.add(new JLabel("ETA min"));
        row2.add(eta);
        p.add(row2);
        p.add(left(why));
        p.add(Box.createVerticalStrut(6));
        p.add(left(assign));

        Runnable runSuggest = () -> {
            AssignmentStrategy s = (AssignmentStrategy) strategyBox.getSelectedItem();
            Team best = s.choose(incident, teams);   // the screen does not care which strategy it is
            if (best == null) {
                why.setText("No team is available.");
                return;
            }
            teamBox.setSelectedItem(best);
            why.setText(describe(best));
        };
        suggest.addActionListener(e -> runSuggest.run());
        strategyBox.addActionListener(e -> runSuggest.run());
        teamBox.addActionListener(e -> why.setText(describe((Team) teamBox.getSelectedItem())));
        runSuggest.run();

        assign.addActionListener(e -> {
            Team team = (Team) teamBox.getSelectedItem();
            if (team == null) return;
            try {
                assignments.assign(incident, team, user.getId(), (Integer) eta.getValue());
                users.logAction(user.getId(), "team_assigned", "incident", incidentId);
                onChange.run();
                rebuild();
            } catch (AlreadyAssignedException ex) {
                Ui.error(this, ex.getMessage());
                onChange.run();
                rebuild();
            } catch (SQLException ex) {
                Ui.error(this, "Database error: " + ex.getMessage());
            }
        });
    }

    private String describe(Team t) {
        if (t == null) return " ";
        String distance = incident.hasLocation()
                ? Math.round(GeoUtils.distanceKm(incident.getLat(), incident.getLng(), t.getLat(), t.getLng())) + " km away"
                : "distance unknown";
        return "<html>" + distance + " · " + t.getActiveAssignments() + " open tasks · skills: " + t.getSkillsText()
                + (t.isAvailable() ? "" : " · <b>not available</b>") + "</html>";
    }

    private void buildSupplySection(JPanel p) throws SQLException {
        p.add(section("Send supplies"));
        List<Supply> all = supplyRepo.findAll();

        // suggested amounts come from the HelpRequest subclasses (polymorphism again)
        Map<String, Integer> suggested = new LinkedHashMap<>();
        for (HelpRequest.SupplyNeed need : incident.requiredResources()) {
            suggested.merge(need.getItem(), need.getQuantity(), Integer::sum);
        }

        DefaultTableModel model = new DefaultTableModel(new String[]{"Item", "In stock", "Send"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 2;
            }

            @Override
            public Class<?> getColumnClass(int col) {
                return col == 0 ? String.class : Integer.class;
            }
        };
        for (Supply s : all) {
            model.addRow(new Object[]{s.getItemName() + " (" + s.getUnit() + ")", s.getStock(), suggested.getOrDefault(s.getItemName(), 0)});
        }
        JTable table = new JTable(model);
        table.setRowHeight(26);
        JScrollPane sp = new JScrollPane(table);
        sp.setAlignmentX(LEFT_ALIGNMENT);
        sp.setPreferredSize(new Dimension(380, 26 * Math.min(all.size(), 8) + 30));
        sp.setMaximumSize(new Dimension(Integer.MAX_VALUE, sp.getPreferredSize().height));
        p.add(sp);
        p.add(Box.createVerticalStrut(6));

        JButton send = new JButton("Send supplies");
        p.add(left(send));
        send.addActionListener(e -> {
            if (table.isEditing()) table.getCellEditor().stopCellEditing();
            Map<Supply, Integer> items = new LinkedHashMap<>();
            for (int r = 0; r < all.size(); r++) {
                Object v = model.getValueAt(r, 2);
                int qty = v == null ? 0 : (Integer) v;
                if (qty < 0) {
                    Ui.error(this, "Amounts cannot be negative.");
                    return;
                }
                if (qty > 0) items.put(all.get(r), qty);
            }
            if (items.isEmpty()) {
                Ui.error(this, "Enter an amount for at least one item.");
                return;
            }
            try {
                inventory.sendSupplies(incidentId, items, user.getId());
                users.logAction(user.getId(), "supplies_sent", "incident", incidentId);
                Ui.info(this, "Supplies recorded. Stock has been updated.");
                onChange.run();
                rebuild();
            } catch (InsufficientStockException ex) {
                Ui.error(this, ex.getMessage() + "\nNothing was taken from stock.");
            } catch (SQLException ex) {
                Ui.error(this, "Database error: " + ex.getMessage());
            }
        });
    }

    private void buildTrustSection(JPanel p) throws SQLException {
        p.add(section("Why the trust score is " + incident.getTrustScore()));
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.setAlignmentX(LEFT_ALIGNMENT);
        int row = 0;
        addSignalRow(grid, row++, "Starting score", TrustScorer.BASE, false);
        for (SignalResult s : incidents.findTrustSignals(incidentId)) {
            addSignalRow(grid, row++, s.getReason(), s.getPoints(), true);
        }
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
        p.add(grid);
        p.add(Box.createVerticalStrut(8));
        JButton recalc = new JButton("Recalculate with latest evidence");
        p.add(left(recalc));
        p.add(left(Ui.muted("A low score only means \"check first\". Nothing is deleted automatically.")));
        recalc.addActionListener(e -> {
            try {
                trust.recalculate(incidentId);
                onChange.run();
                rebuild();
            } catch (SQLException ex) {
                Ui.error(this, "Database error: " + ex.getMessage());
            }
        });
    }

    private void addSignalRow(JPanel grid, int row, String reason, int points, boolean signed) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = row;
        g.insets = new Insets(2, 0, 2, 10);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        grid.add(new JLabel(reason), g);
        g.gridx = 1;
        g.weightx = 0;
        JLabel value = Ui.bold((signed && points > 0 ? "+" : "") + points);
        if (signed) value.setForeground(points >= 0 ? Ui.GOOD : Ui.CRITICAL);
        grid.add(value, g);
    }

    // ---------------- small layout helpers ----------------

    /** A label that wraps long text. The text is escaped so a message cannot inject HTML into the label. */
    private JLabel wrapped(String text, int width) {
        String safe = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return new JLabel("<html><body style='width:" + width + "px'>" + safe + "</body></html>");
    }

    private JPanel column() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));
        return p;
    }

    private JPanel flowRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        return row;
    }

    private JComponent section(String text) {
        JLabel label = Ui.bold(text);
        label.setBorder(BorderFactory.createEmptyBorder(16, 0, 8, 0));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private <T extends Component> T left(T c) {
        if (c instanceof JComponent) ((JComponent) c).setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }
}
