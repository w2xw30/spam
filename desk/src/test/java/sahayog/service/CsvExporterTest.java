package sahayog.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvExporterTest {

    @Test
    void writesHeaderAndRows(@TempDir Path dir) throws IOException {
        File file = dir.resolve("queue.csv").toFile();
        String[][] rows = {{"SHY-000001", "Critical"}, {"SHY-000002", "Low"}};
        new CsvExporter().export(new String[]{"Ref", "Urgency"}, rows, file);

        List<String> lines = Files.readAllLines(file.toPath());
        assertEquals(3, lines.size());
        assertEquals("Ref,Urgency", lines.get(0));
        assertEquals("SHY-000002,Low", lines.get(2));
    }

    @Test
    void escapesCommasAndQuotes() {
        assertEquals("\"Barhabise, Sindhupalchowk\"", CsvExporter.escape("Barhabise, Sindhupalchowk"));
        assertEquals("\"he said \"\"help\"\"\"", CsvExporter.escape("he said \"help\""));
        assertEquals("", CsvExporter.escape(null));
    }
}
