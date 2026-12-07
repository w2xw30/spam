package sahayog.ui;

import sahayog.db.UserRepository;
import sahayog.model.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.sql.SQLException;
import java.util.Optional;

/** Separate login window for the Admin Desk. Only admin and coordinator accounts can get in. */
public class LoginFrame extends JFrame {
    private final JTextField emailField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel message = Ui.muted(" ");
    private final UserRepository users = new UserRepository();

    public LoginFrame() {
        super("Sahayog Admin Desk");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(32, 40, 32, 40));

        addLeft(form, Ui.title("Admin Desk"));
        addLeft(form, Ui.muted("For admins and coordinators"));
        form.add(Box.createVerticalStrut(24));
        addField(form, "Email", emailField);
        addField(form, "Password", passwordField);
        JButton loginButton = new JButton("Log in");
        addLeft(form, loginButton);
        form.add(Box.createVerticalStrut(10));
        addLeft(form, message);

        JPanel centre = new JPanel(new GridBagLayout());   // keeps the form in the middle of the window
        centre.add(form);
        setContentPane(centre);

        loginButton.addActionListener(e -> login());
        getRootPane().setDefaultButton(loginButton);   // Enter key also logs in

        setSize(440, 400);
        setLocationRelativeTo(null);
    }

    private void addLeft(JPanel form, javax.swing.JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        form.add(c);
    }

    private void addField(JPanel form, String text, JTextField field) {
        addLeft(form, Ui.bold(text));
        form.add(Box.createVerticalStrut(4));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        addLeft(form, field);
        form.add(Box.createVerticalStrut(14));
    }

    private void login() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            message.setText("Enter your email and password.");
            return;
        }
        try {
            Optional<User> user = users.login(email, password);
            if (user.isEmpty()) {
                message.setText("Wrong email or password, or not an admin/coordinator account.");
                passwordField.setText("");
                return;
            }
            users.logAction(user.get().getId(), "desk_login", "user", user.get().getId());
            new MainFrame(user.get()).setVisible(true);
            dispose();
        } catch (SQLException ex) {
            message.setText("Cannot reach the database. Is MySQL running?");
        }
    }
}
