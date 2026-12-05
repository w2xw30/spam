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
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.sql.SQLException;
import java.util.Optional;

public class LoginFrame extends JFrame {
    private final JTextField emailField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel message = Ui.muted(" ");
    private final UserRepository users = new UserRepository();

    public LoginFrame() {
        super("Sahayog Relief Desk");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(32, 40, 32, 40));

        JLabel title = Ui.title("Relief Desk");
        JLabel subtitle = Ui.muted("For coordinators and hotline operators");
        JButton loginButton = new JButton("Log in");

        for (Component c : new Component[]{title, subtitle}) {
            ((JLabel) c).setAlignmentX(LEFT_ALIGNMENT);
            form.add(c);
        }
        form.add(Box.createVerticalStrut(24));
        addField(form, "Email", emailField);
        addField(form, "Password", passwordField);
        loginButton.setAlignmentX(LEFT_ALIGNMENT);
        form.add(loginButton);
        form.add(Box.createVerticalStrut(10));
        message.setAlignmentX(LEFT_ALIGNMENT);
        form.add(message);

        JPanel centre = new JPanel(new GridBagLayout());
        centre.add(form);
        setContentPane(centre);

        loginButton.addActionListener(e -> login());
        passwordField.addActionListener(e -> login());   // Enter key
        getRootPane().setDefaultButton(loginButton);

        setSize(440, 400);
        setLocationRelativeTo(null);
    }

    private void addField(JPanel form, String text, JTextField field) {
        JLabel label = Ui.bold(text);
        label.setAlignmentX(LEFT_ALIGNMENT);
        field.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        form.add(label);
        form.add(Box.createVerticalStrut(4));
        form.add(field);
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
                message.setText("Wrong email or password, or not a staff account.");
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
