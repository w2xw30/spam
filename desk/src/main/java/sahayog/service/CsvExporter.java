package sahayog.service;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

/** Writes a table (2D array of rows and columns) to a CSV file that Excel can open. */
public class CsvExporter {

    public void export(String[] header, String[][] rows, File file) throws IOException {
        try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8)) {
            out.println(joinRow(header));
            for (String[] row : rows) {
                out.println(joinRow(row));
            }
        }
    }

    private String joinRow(String[] cells) {
        StringBuilder line = new StringBuilder();
        for (int k = 0; k < cells.length; k++) {
            if (k > 0) {
                line.append(',');
            }
            line.append(escape(cells[k]));
        }
        return line.toString();
    }

    /** A value with a comma or quote must be wrapped in quotes, and quotes inside doubled. */
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
