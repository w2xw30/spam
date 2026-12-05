package sahayog.ui;

import sahayog.db.SupplyRepository;
import sahayog.model.Supply;
import sahayog.model.User;
import sahayog.service.CsvImporter;
import sahayog.service.InventoryService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Relief stock: see levels, receive stock, import a supply list from CSV. */
public class SuppliesPanel extends JPanel {
    private final User user;
    private final SupplyRepository repo = new SupplyRepository();
    private final InventoryService inventory = new InventoryService();
    private List<Supply> supplies = new ArrayList<>();

    // HashMap of item name -> stock, used for the low stock message
    private final Map<String, Integer> stockByName = new HashMap<>();

    private final DefaultTableModel stockModel = readOnly(new String[]{"Item", "Unit", "In stock", "Minimum", "State"});
    private final DefaultTableModel movesModel = readOnly(new String[]{"When", "Item", "Change", "Incident", "By", "Note"});
    private final JTable stockTable = new JTable(stockModel);

    public SuppliesPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(0, 10));
        Ui.pad(this, 16);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton receive = new JButton("Receive stock");
        JButton importCsv = new JButton("Import CSV");
        JButton refresh = new JButton("Refresh");
        bar.add(receive);
        bar.add(importCsv);
        bar.add(refresh);
        bar.add(Ui.muted("CSV columns: item,unit,quantity,low_threshold"));

        stockTable.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, r, c);
                if (!s) comp.setForeground("Low".equals(v) ? Ui.CRITICAL : Ui.GOOD);
                return comp;
            }
        });

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, framed(stockTable), framed(new JTable(movesModel)));
        split.setResizeWeight(0.55);
        split.setBorder(null);

        add(bar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        refresh.addActionListener(e -> reload());
        receive.addActionListener(e -> receiveStock());
        importCsv.addActionListener(e -> importCsv());
        reload();
    }

    private static DefaultTableModel readOnly(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    private JScrollPane framed(JTable table) {
        table.setFillsViewportHeight(true);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        return sp;
    }

    private void reload() {
        try {
            supplies = repo.findAll();
            stockModel.setRowCount(0);
            stockByName.clear();
            for (Supply s : supplies) {
                stockByName.put(s.getItemName(), s.getStock());
                stockModel.addRow(new Object[]{s.getItemName(), s.getUnit(), s.getStock(), s.getLowThreshold(), s.isLow() ? "Low" : "OK"});
            }
            movesModel.setRowCount(0);
            for (String[] row : repo.recentMovements(50)) {
                movesModel.addRow(row);
            }
        } catch (SQLException e) {
            Ui.error(this, "Cannot load supplies: " + e.getMessage());
        }
    }

    private void receiveStock() {
        int row = stockTable.getSelectedRow();
        if (row < 0) {
            Ui.error(this, "Select an item in the table first.");
            return;
        }
        Supply supply = supplies.get(row);
        JSpinner qty = new JSpinner(new SpinnerNumberModel(10, 1, 100000, 1));
        JTextField note = new JTextField("Donation received");
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(Ui.bold("Quantity of " + supply.getItemName() + " (" + supply.getUnit() + ")"));
        form.add(qty);
        form.add(Ui.bold("Note"));
        form.add(note);
        if (JOptionPane.showConfirmDialog(this, form, "Receive stock", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            inventory.receiveStock(supply, (Integer) qty.getValue(), user.getId(), note.getText().trim());
            reload();
        } catch (SQLException e) {
            Ui.error(this, "Not saved: " + e.getMessage());
        }
    }

    private void importCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files", "csv"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        List<String> errors = new ArrayList<>();
        try {
            List<CsvImporter.SupplyRow> rows = new CsvImporter().readSupplies(file, errors);
            for (CsvImporter.SupplyRow r : rows) {
                repo.addOrIncrease(r.item, r.unit, r.quantity, r.lowThreshold);
            }
            reload();
            String message = rows.size() + " rows imported.";
            if (!errors.isEmpty()) {
                message += "\n" + errors.size() + " rows skipped:\n" + String.join("\n", errors);
            }
            Ui.info(this, message);
        } catch (IOException e) {
            Ui.error(this, "Cannot read the file: " + e.getMessage());
        } catch (SQLException e) {
            Ui.error(this, "Database error: " + e.getMessage());
        }
    }
}
