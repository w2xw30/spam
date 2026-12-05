package sahayog.ui;

import sahayog.db.ConnectionManager;
import sahayog.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/** Main window after login. Each tab is its own panel class. */
public class MainFrame extends JFrame {

    public MainFrame(User user) {
        super("Sahayog Relief Desk");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Ui.LINE),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        header.add(Ui.title("Sahayog Relief Desk"), BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.add(Ui.muted(user.getName() + " · " + user.getRole()));
        JButton logout = new JButton("Log out");
        right.add(logout);
        header.add(right, BorderLayout.EAST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Queue", new QueuePanel(user));
        tabs.addTab("Hotline", new HotlinePanel(user));
        if (user.canManage()) {
            tabs.addTab("Supplies", new SuppliesPanel(user));
            tabs.addTab("Teams", new TeamsPanel());
            tabs.addTab("Situation report", new ReportsPanel());
        }

        setLayout(new BorderLayout());
        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        logout.addActionListener(e -> {
            ConnectionManager.close();
            dispose();
            new LoginFrame().setVisible(true);
        });

        setSize(1180, 720);
        setLocationRelativeTo(null);
    }
}
