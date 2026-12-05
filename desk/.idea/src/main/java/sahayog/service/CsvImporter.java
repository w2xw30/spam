package sahayog.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Reads a supply list CSV with columns: item,unit,quantity,low_threshold */
public class CsvImporter {

    public static class SupplyRow {
        public final String item;
        public final String unit;
        public final int quantity;
        public final int lowThreshold;

        public SupplyRow(String item, String unit, int quantity, int lowThreshold) {
            this.item = item;
            this.unit = unit;
            this.quantity = quantity;
            this.lowThreshold = lowThreshold;
        }
    }

    /** Good rows go in the result; bad rows are described in errors so the user can fix them. */
    public List<SupplyRow> readSupplies(File file, List<String> errors) throws IOException {
        List<SupplyRow> rows = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            String line = reader.readLine();   // header
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) continue;
                String[] parts = line.split(",");
                if (parts.length < 3) {
                    errors.add("Line " + lineNo + ": needs item, unit and quantity");
                    continue;
                }
                try {
                    int qty = Integer.parseInt(parts[2].trim());
                    int low = parts.length > 3 ? Integer.parseInt(parts[3].trim()) : 10;
                    if (qty < 0 || parts[0].isBlank()) throw new NumberFormatException();
                    rows.add(new SupplyRow(parts[0].trim(), parts[1].trim(), qty, low));
                } catch (NumberFormatException e) {
                    errors.add("Line " + lineNo + ": quantity must be a whole number of 0 or more");
                }
            }
        }
        return rows;
    }
}
