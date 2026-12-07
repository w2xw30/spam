package sahayog.service;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import sahayog.db.ConnectionManager;
import sahayog.db.IncidentRepository;
import sahayog.db.SupplyRepository;
import sahayog.db.TeamRepository;
import sahayog.exceptions.AlreadyAssignedException;
import sahayog.exceptions.InsufficientStockException;
import sahayog.exceptions.InvalidStatusException;
import sahayog.model.Incident;
import sahayog.model.Status;
import sahayog.model.Supply;
import sahayog.model.Team;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Runs against the real sahayog database (skipped if MySQL is not running).
 * Creates its own test incident and deletes it afterwards.
 */
class DatabaseIntegrationTest {
    private static int incidentId;

    @BeforeAll
    static void setUp() throws SQLException {
        boolean dbUp;
        try {
            ConnectionManager.get();
            dbUp = true;
        } catch (SQLException e) {
            dbUp = false;
        }
        assumeTrue(dbUp, "MySQL is not running, skipping database tests");

        try (Statement st = ConnectionManager.get().createStatement()) {
            st.executeUpdate("INSERT INTO incidents (category, needs, urgency, status, summary) "
                    + "VALUES ('request', 'rescue', 'critical', 'verified', 'JUnit test incident')", Statement.RETURN_GENERATED_KEYS);
            ResultSet keys = st.getGeneratedKeys();
            keys.next();
            incidentId = keys.getInt(1);
        }
    }

    @AfterAll
    static void tearDown() throws SQLException {
        if (incidentId > 0) {
            Connection c = ConnectionManager.get();
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM assignments WHERE incident_id = ?")) {
                ps.setInt(1, incidentId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM incidents WHERE id = ?")) {
                ps.setInt(1, incidentId);
                ps.executeUpdate();
            }
        }
    }

    @Test
    void secondAssignmentFails() throws Exception {
        IncidentRepository repo = new IncidentRepository();
        Team team = new TeamRepository().findAll().get(0);

        // two coordinators opened the same incident
        Incident first = repo.findById(incidentId).orElseThrow();
        Incident second = repo.findById(incidentId).orElseThrow();

        repo.assignTeam(first, team, 2, 30);
        assertEquals(Status.ASSIGNED, first.getStatus());
        assertThrows(AlreadyAssignedException.class, () -> repo.assignTeam(second, team, 2, 30));

        // the stale copy also cannot change status (version check)
        assertThrows(InvalidStatusException.class, () -> repo.updateStatus(second, Status.FAKE, 2, null));
    }

    @Test
    void cannotSendMoreThanInStock() throws Exception {
        SupplyRepository supplies = new SupplyRepository();
        Supply item = supplies.findAll().get(0);
        int before = item.getStock();

        assertThrows(InsufficientStockException.class, () -> supplies.useStock(item, before + 1000, 2, "JUnit"));

        // nothing was saved
        assertEquals(before, supplies.findById(item.getId()).orElseThrow().getStock());
    }
}
