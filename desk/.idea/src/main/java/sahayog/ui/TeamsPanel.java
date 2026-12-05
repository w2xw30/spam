package sahayog.ui;

import sahayog.db.TeamRepository;
import sahayog.model.Team;
import sahayog.model.Volunteer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TeamsPanel extends JPanel {
    private final TeamRepository repo = new TeamRepository();
    private List<Team> teams = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Team", "Skills", "Base", "Open tasks", "Members", "Available"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public TeamsPanel() {
        setLayout(new BorderLayout(0, 10));
        Ui.pad(this, 16);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton toggle = new JButton("Change availability");
        JButton refresh = new JButton("Refresh");
        bar.add(toggle);
        bar.add(refresh);
        bar.add(Ui.muted("Unavailable teams are never suggested."));

        table.setFillsViewportHeight(true);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        add(bar, BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);

        refresh.addActionListener(e -> reload());
        toggle.addActionListener(e -> toggleSelected());
        reload();
    }

    private void reload() {
        try {
            teams = repo.findAll();
            model.setRowCount(0);
            for (Team t : teams) {
                List<String> names = new ArrayList<>();
                for (Volunteer v : t.getMembers()) names.add(v.getName());
                model.addRow(new Object[]{t.getName(), t.getSkillsText(), t.getBaseName(), t.getActiveAssignments(),
                        names.isEmpty() ? "-" : String.join(", ", names), t.isAvailable() ? "Yes" : "No"});
            }
        } catch (SQLException e) {
            Ui.error(this, "Cannot load teams: " + e.getMessage());
        }
    }

    private void toggleSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.error(this, "Select a team first.");
            return;
        }
        Team t = teams.get(row);
        try {
            repo.setAvailable(t.getId(), !t.isAvailable());
            reload();
        } catch (SQLException e) {
            Ui.error(this, "Not saved: " + e.getMessage());
        }
    }
}
