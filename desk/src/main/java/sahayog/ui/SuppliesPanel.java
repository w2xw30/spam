package sahayog.ui;

import sahayog.db.SupplyRepository;
import sahayog.exceptions.InsufficientStockException;
import sahayog.model.Supply;
import sahayog.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Relief stock: see levels, add stock that arrived, take out stock that was sent. */
public class SuppliesPanel extends JPanel {
    private final User user;
    private final SupplyRepository repo = new SupplyRepository();
    private List<Supply> supplies = new ArrayList<>();

    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Item", "Unit", "In stock", "Minimum", "State"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public SuppliesPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(0, 10));
        Ui.pad(this, 16);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton addStock = new JButton("Add stock");
        JButton useStock = new JButton("Send out");
        JButton refresh = new JButton("Refresh");
        bar.add(addStock);
        bar.add(useStock);
        bar.add(refresh);
        bar.add(Ui.muted("Select an item first. \"Low\" means at or below the minimum."));

        table.setFillsViewportHeight(true);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        add(bar, BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);

        refresh.addActionListener(e -> reload());
        addStock.addActionListener(e -> changeStock(true));
        useStock.addActionListener(e -> changeStock(false));
        reload();
    }

    private void reload() {
        try {
            supplies = repo.findAll();
            model.setRowCount(0);
            for (Supply s : supplies) {
                model.addRow(new Object[]{s.getItemName(), s.getUnit(), s.getStock(), s.getLowThreshold(), s.isLow() ? "Low" : "OK"});
            }
        } catch (SQLException e) {
            Ui.error(this, "Cannot load supplies: " + e.getMessage());
        }
    }

    /** Asks for a quantity and a note, then adds or removes stock. */
    private void changeStock(boolean adding) {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.error(this, "Select an item in the table first.");
            return;
        }
        Supply supply = supplies.get(row);
        JSpinner qty = new JSpinner(new SpinnerNumberModel(10, 1, 100000, 1));
        JTextField note = new JTextField(adding ? "Donation received" : "Sent to the field");
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(Ui.bold("Quantity of " + supply.getItemName() + " (" + supply.getUnit() + ")"));
        form.add(qty);
        form.add(Ui.bold("Note"));
        form.add(note);
        String title = adding ? "Add stock" : "Send out";
        if (JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            if (adding) {
                repo.addStock(supply, (Integer) qty.getValue(), user.getId(), note.getText().trim());
            } else {
                repo.useStock(supply, (Integer) qty.getValue(), user.getId(), note.getText().trim());
            }
        } catch (InsufficientStockException e) {
            Ui.error(this, e.getMessage());
        } catch (SQLException e) {
            Ui.error(this, "Not saved: " + e.getMessage());
        }
        reload();
    }
}
