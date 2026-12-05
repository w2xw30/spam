package sahayog.ui;

import sahayog.db.IncidentRepository;
import sahayog.service.CsvExporter;
import sahayog.service.ReportService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;

/** Situation report: incidents per district and type, from the 2D array in ReportService. */
public class ReportsPanel extends JPanel {
    private final IncidentRepository incidents = new IncidentRepository();
    private final ReportService reports = new ReportService();
    private final DefaultTableModel model;
    private int[][] matrix = new int[0][0];

    public ReportsPanel() {
        setLayout(new BorderLayout(0, 10));
        Ui.pad(this, 16);

        String[] columns = new String[ReportService.CATEGORIES.length + 2];
        columns[0] = "District";
        for (int k = 0; k < ReportService.CATEGORIES.length; k++) {
            columns[k + 1] = Ui.label(ReportService.CATEGORIES[k]);
        }
        columns[columns.length - 1] = "Total";
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton refresh = new JButton("Refresh");
        JButton export = new JButton("Export CSV");
        bar.add(refresh);
        bar.add(export);
        bar.add(Ui.muted("All incidents except fake ones. Districts with no incidents are hidden."));

        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        add(bar, BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);

        refresh.addActionListener(e -> reload());
        export.addActionListener(e -> export());
        reload();
    }

    private void reload() {
        try {
            matrix = reports.buildMatrix(incidents.findAllForReport());
            model.setRowCount(0);
            for (int row = 0; row < matrix.length; row++) {
                int total = ReportService.rowTotal(matrix[row]);
                if (total == 0) continue;
                Object[] cells = new Object[matrix[row].length + 2];
                cells[0] = ReportService.districtName(row);
                for (int col = 0; col < matrix[row].length; col++) {
                    cells[col + 1] = matrix[row][col];
                }
                cells[cells.length - 1] = total;
                model.addRow(cells);
            }
        } catch (SQLException e) {
            Ui.error(this, "Cannot load report: " + e.getMessage());
        }
    }

    private void export() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("situation-report.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            new CsvExporter().exportMatrix(matrix, chooser.getSelectedFile());
            Ui.info(this, "Saved to " + chooser.getSelectedFile().getAbsolutePath());
        } catch (IOException e) {
            Ui.error(this, "Cannot save: " + e.getMessage());
        }
    }
}
