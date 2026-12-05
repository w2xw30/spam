package sahayog;

import com.formdev.flatlaf.FlatLightLaf;
import sahayog.ui.LoginFrame;
import sahayog.ui.Ui;

import javax.swing.SwingUtilities;

/** Starts the Sahayog Relief Desk. */
public class App {
    public static void main(String[] args) {
        FlatLightLaf.setup();
        Ui.applyDefaults();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
