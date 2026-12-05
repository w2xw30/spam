package sahayog.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sahayog.model.Incident;
import sahayog.model.Status;
import sahayog.model.Urgency;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    private Incident inc(String category, String district) {
        Incident i = new Incident(1, category, Urgency.LOW, Status.NEW, "x");
        if (district != null) i.setPlace("p", district, 0, 0);
        return i;
    }

    @Test
    void matrixCountsPerDistrictAndCategory() {
        List<Incident> list = List.of(inc("request", "Kathmandu"), inc("request", "Kathmandu"),
                inc("damage", "Gorkha"), inc("request", null));
        int[][] m = new ReportService().buildMatrix(list);

        int ktm = indexOf("Kathmandu");
        assertEquals(2, m[ktm][0]);                               // request
        assertEquals(1, m[indexOf("Gorkha")][2]);                 // damage
        assertEquals(1, m[ReportService.DISTRICTS.length][0]);    // unknown place row
        assertEquals(76, m.length);                               // 75 districts + unknown
    }

    @Test
    void exportWritesOnlyDistrictsWithIncidents(@TempDir Path dir) throws IOException {
        int[][] m = new ReportService().buildMatrix(List.of(inc("request", "Kathmandu"), inc("damage", "Kathmandu")));
        File file = dir.resolve("report.csv").toFile();
        new CsvExporter().exportMatrix(m, file);

        List<String> lines = Files.readAllLines(file.toPath());
        assertEquals(2, lines.size());
        assertEquals("district,request,people_affected,damage,help_offered,not_actionable,total", lines.get(0));
        assertEquals("Kathmandu,1,0,1,0,0,2", lines.get(1));
    }

    @Test
    void importerSkipsBadRows(@TempDir Path dir) throws IOException {
        Path csv = dir.resolve("supplies.csv");
        Files.writeString(csv, "item,unit,quantity,low_threshold\nRice,kg,500,100\nBroken row\nSoap,piece,abc,5\nTent,piece,20\n");
        List<String> errors = new ArrayList<>();
        List<CsvImporter.SupplyRow> rows = new CsvImporter().readSupplies(csv.toFile(), errors);

        assertEquals(2, rows.size());
        assertEquals("Rice", rows.get(0).item);
        assertEquals(10, rows.get(1).lowThreshold);   // default when missing
        assertEquals(2, errors.size());
    }

    @Test
    void csvEscapesCommas() {
        assertEquals("\"Unknown, place\"", CsvExporter.escape("Unknown, place"));
    }

    private int indexOf(String district) {
        for (int k = 0; k < ReportService.DISTRICTS.length; k++) {
            if (ReportService.DISTRICTS[k].equals(district)) return k;
        }
        return -1;
    }
}
