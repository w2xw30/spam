package sahayog.ui;

import sahayog.db.IncidentRepository;
import sahayog.db.TeamRepository;
import sahayog.db.UserRepository;
import sahayog.exceptions.AlreadyAssignedException;
import sahayog.exceptions.InvalidStatusException;
import sahayog.model.Incident;
import sahayog.model.Status;
import sahayog.model.StatusChange;
import sahayog.model.Team;
import sahayog.model.User;
import sahayog.strategy.AssignmentStrategy;
import sahayog.strategy.LeastBusyStrategy;
import sahayog.strategy.NearestTeamStrategy;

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
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Separate window for one incident: details, change status, assign a team, history. */
public class IncidentDialog extends JDialog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("d MMM, HH:mm");

    private final int incidentId;
    private final User user;
    private final Runnable onChange;   // tells the queue to refresh

    private final IncidentRepository incidents = new IncidentRepository();
    private final TeamRepository teamRepo = new TeamRepository();
    private final UserRepository users = new UserRepository();

    private Incident incident;

    public IncidentDialog(Window owner, int incidentId, User user, Runnable onChange) {
        super(owner, "Incident", ModalityType.MODELESS);
        this.incidentId = incidentId;
        this.user = user;
        this.onChange = onChange;
        setSize(640, 680);
        setLocationRelativeTo(owner);
        rebuild();
    }

    /** Loads the incident again and redraws the window (after every change). */
    private void rebuild() {
        try {
            incident = incidents.findById(incidentId).orElse(null);
            if (incident == null) {
                Ui.error(this, "This incident no longer exists.");
                dispose();
                return;
            }
            setTitle(incident.getReference() + " · Sahayog");

            JPanel page = new JPanel();
            page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
            page.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

            addRow(page, Ui.title(incident.getReference() + "   " + incident.getStatus().label()));
            addRow(page, Ui.muted(Ui.label(incident.getCategory()) + " · received " + incident.getCreatedAt().format(TIME)
                    + " · priority score " + incident.priorityScore()));
            addRow(page, Box.createVerticalStrut(12));
            addRow(page, wrapped(incident.getSummary()));

            addRow(page, section("Details"));
            addRow(page, buildFacts());

            addRow(page, section("Change status"));
            buildStatusSection(page);

            if (incident.getStatus() == Status.VERIFIED) {
                addRow(page, section("Assign a team"));
                buildAssignSection(page);
            }

            addRow(page, section("History"));
            for (StatusChange h : incident.getHistory()) {
                String line = h.getChangedAt().format(TIME) + "   " + Ui.label(h.getTo())
                        + (h.getChangedBy() != null ? " · " + h.getChangedBy() : "")
                        + (h.getNote() != null ? " · " + h.getNote() : "");
                addRow(page, wrapped(line));
            }

            JScrollPane scroll = new JScrollPane(page);
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            setContentPane(scroll);
            revalidate();
            repaint();
        } catch (SQLException e) {
            Ui.error(this, "Database error: " + e.getMessage());
        }
    }

    private JPanel buildFacts() {
        JPanel facts = new JPanel(new GridLayout(0, 2, 12, 6));
        JLabel urgency = Ui.bold(incident.getUrgency().label());
        urgency.setForeground(Ui.urgencyColour(incident.getUrgency()));
        JLabel trust = Ui.bold(incident.getTrustScore() + " / 100");
        trust.setForeground(Ui.trustColour(incident.getTrustScore()));

        facts.add(Ui.muted("Urgency"));
        facts.add(urgency);
        facts.add(Ui.muted("Needs"));
        facts.add(new JLabel(incident.getNeedsText()));
        facts.add(Ui.muted("Place"));
        facts.add(new JLabel(incident.getPlaceText()));
        facts.add(Ui.muted("People"));
        facts.add(new JLabel(incident.getPeopleCount() > 0 ? String.valueOf(incident.getPeopleCount()) : "Not mentioned"));
        facts.add(Ui.muted("Reports"));
        facts.add(new JLabel(String.valueOf(incident.getReportCount())));
        facts.add(Ui.muted("Trust score"));
        facts.add(trust);
        facts.setMaximumSize(new Dimension(420, facts.getPreferredSize().height));
        return facts;
    }

    private void buildStatusSection(JPanel page) {
        List<Status> next = incident.getStatus().allowedNext();
        if (next.isEmpty()) {
            addRow(page, Ui.muted("Resolved. No more changes."));
            return;
        }
        JTextField note = new JTextField();
        note.putClientProperty("JTextField.placeholderText", "Note (optional)");
        note.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        addRow(page, note);
        addRow(page, Box.createVerticalStrut(8));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        for (Status s : next) {
            if (s == Status.ASSIGNED) {
                continue;   // assigning is done in the "Assign a team" section
            }
            String text = s == Status.FAKE ? "Mark fake" : s == Status.NEW ? "Reopen" : s.label();
            JButton b = new JButton(text);
            if (s == Status.FAKE) {
                b.setForeground(Ui.RED);
            }
            b.addActionListener(e -> changeStatus(s, note.getText()));
            buttons.add(b);
            buttons.add(Box.createHorizontalStrut(6));
        }
        addRow(page, buttons);
    }

    private void changeStatus(Status to, String note) {
        try {
            incidents.updateStatus(incident, to, user.getId(), note);
            users.logAction(user.getId(), "status_" + to.toDb(), "incident", incidentId);
            onChange.run();
            rebuild();
        } catch (InvalidStatusException e) {
            Ui.error(this, e.getMessage());
            rebuild();
        } catch (SQLException e) {
            Ui.error(this, "Database error: " + e.getMessage());
        }
    }

    private void buildAssignSection(JPanel page) throws SQLException {
        List<Team> teams = teamRepo.findAll();
        AssignmentStrategy[] strategies = {new NearestTeamStrategy(), new LeastBusyStrategy()};

        JComboBox<AssignmentStrategy> strategyBox = new JComboBox<>(strategies);
        strategyBox.setRenderer((list, value, index, selected, focus) -> new JLabel(" " + value.getName()));
        JComboBox<Team> teamBox = new JComboBox<>(teams.toArray(new Team[0]));
        JSpinner eta = new JSpinner(new SpinnerNumberModel(45, 5, 1440, 5));
        JLabel why = Ui.muted(" ");
        JButton assign = new JButton("Assign team");

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row1.add(new JLabel("Suggest by"));
        row1.add(strategyBox);
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row2.add(new JLabel("Team"));
        row2.add(teamBox);
        row2.add(new JLabel("ETA (min)"));
        row2.add(eta);
        addRow(page, row1);
        addRow(page, Box.createVerticalStrut(6));
        addRow(page, row2);
        addRow(page, why);
        addRow(page, Box.createVerticalStrut(6));
        addRow(page, assign);

        // pick a team with the chosen strategy. The screen does not care which strategy it is (polymorphism).
        Runnable suggest = () -> {
            AssignmentStrategy s = (AssignmentStrategy) strategyBox.getSelectedItem();
            Team best = s.choose(incident, teams);
            if (best == null) {
                why.setText("No team is available.");
                return;
            }
            teamBox.setSelectedItem(best);
        };
        strategyBox.addActionListener(e -> suggest.run());
        teamBox.addActionListener(e -> why.setText(describe((Team) teamBox.getSelectedItem())));
        suggest.run();
        why.setText(describe((Team) teamBox.getSelectedItem()));

        assign.addActionListener(e -> {
            Team team = (Team) teamBox.getSelectedItem();
            if (team == null) {
                return;
            }
            try {
                incidents.assignTeam(incident, team, user.getId(), (Integer) eta.getValue());
                users.logAction(user.getId(), "team_assigned", "incident", incidentId);
            } catch (AlreadyAssignedException ex) {
                Ui.error(this, ex.getMessage());
            } catch (SQLException ex) {
                Ui.error(this, "Database error: " + ex.getMessage());
            }
            onChange.run();
            rebuild();
        });
    }

    private String describe(Team t) {
        if (t == null) {
            return " ";
        }
        String distance = incident.hasLocation()
                ? Math.round(NearestTeamStrategy.distanceKm(incident.getLat(), incident.getLng(), t.getLat(), t.getLng())) + " km away"
                : "distance unknown";
        return distance + " · " + t.getActiveAssignments() + " open tasks · skills: " + t.getSkillsText()
                + (t.isAvailable() ? "" : " · NOT AVAILABLE");
    }

    // ---------- small layout helpers ----------

    private void addRow(JPanel page, java.awt.Component c) {
        if (c instanceof JComponent) {
            ((JComponent) c).setAlignmentX(LEFT_ALIGNMENT);
        }
        page.add(c);
    }

    private JLabel section(String text) {
        JLabel label = Ui.bold(text);
        label.setBorder(BorderFactory.createEmptyBorder(18, 0, 8, 0));
        return label;
    }

    /** A label that wraps long text. The text is escaped so a message cannot inject HTML into the label. */
    private JLabel wrapped(String text) {
        String safe = text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return new JLabel("<html><body style='width:520px'>" + safe + "</body></html>");
    }
}
