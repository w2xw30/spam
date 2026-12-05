package sahayog.service;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

public class CsvExporter {

    /** Writes the situation report matrix. Districts with no incidents are skipped. */
    public void exportMatrix(int[][] matrix, File file) throws IOException {
        try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8)) {
            out.print("district");
            for (String c : ReportService.CATEGORIES) {
                out.print("," + c);
            }
            out.println(",total");
            for (int row = 0; row < matrix.length; row++) {
                int total = ReportService.rowTotal(matrix[row]);
                if (total == 0) continue;
                out.print(escape(ReportService.districtName(row)));
                for (int n : matrix[row]) {
                    out.print("," + n);
                }
                out.println("," + total);
            }
        }
    }

    static String escape(String value) {
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
