package sahayog.db;

import sahayog.exceptions.AlreadyAssignedException;
import sahayog.exceptions.InvalidStatusException;
import sahayog.model.Incident;
import sahayog.model.Status;
import sahayog.model.StatusChange;
import sahayog.model.Team;
import sahayog.model.Urgency;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class IncidentRepository implements Repository<Incident> {

    private static final String SELECT =
            "SELECT i.*, p.name AS place_name, p.district, p.lat, p.lng FROM incidents i LEFT JOIN places p ON p.id = i.place_id ";

    /** All open incidents (not resolved, not fake). */
    @Override
    public List<Incident> findAll() throws SQLException {
        List<Incident> list = new ArrayList<>();
        String sql = SELECT + "WHERE i.status NOT IN ('resolved','fake') ORDER BY i.created_at";
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    @Override
    public Optional<Incident> findById(int id) throws SQLException {
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(SELECT + "WHERE i.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Incident incident = map(rs);
                loadHistory(incident);
                return Optional.of(incident);
            }
        }
    }

    private Incident map(ResultSet rs) throws SQLException {
        Incident i = new Incident(rs.getInt("id"), rs.getString("category"), Urgency.fromDb(rs.getString("urgency")),
                Status.fromDb(rs.getString("status")), rs.getString("summary"));
        i.setPeopleCount(rs.getInt("people_count"));   // set before needs: the requests use the people count
        i.setNeeds(rs.getString("needs"));
        i.setTrustScore(rs.getInt("trust_score"));
        i.setReportCount(rs.getInt("report_count"));
        i.setVersion(rs.getInt("version"));
        i.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        if (rs.getString("place_name") != null) {
            i.setPlace(rs.getString("place_name"), rs.getString("district"), rs.getDouble("lat"), rs.getDouble("lng"));
        }
        return i;
    }

    private void loadHistory(Incident incident) throws SQLException {
        String sql = "SELECT h.*, u.name FROM status_history h LEFT JOIN users u ON u.id = h.changed_by "
                + "WHERE h.incident_id = ? ORDER BY h.changed_at, h.id";
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql)) {
            ps.setInt(1, incident.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    incident.getHistory().add(new StatusChange(rs.getString("from_status"), rs.getString("to_status"),
                            rs.getString("name"), rs.getString("note"), rs.getTimestamp("changed_at").toLocalDateTime()));
                }
            }
        }
    }

    /**
     * Changes the status in one transaction. The "version = ?" check stops two people from
     * overwriting each other's change (if someone else saved first, 0 rows are updated).
     */
    public void updateStatus(Incident incident, Status to, int userId, String note) throws SQLException, InvalidStatusException {
        if (!incident.getStatus().canMoveTo(to)) {
            throw new InvalidStatusException("Cannot change from " + incident.getStatus().label() + " to " + to.label());
        }
        Connection c = ConnectionManager.get();
        c.setAutoCommit(false);
        try {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE incidents SET status = ?, version = version + 1 WHERE id = ? AND version = ?")) {
                ps.setString(1, to.toDb());
                ps.setInt(2, incident.getId());
                ps.setInt(3, incident.getVersion());
                if (ps.executeUpdate() == 0) {
                    throw new InvalidStatusException("Someone else changed this incident. Refresh and try again.");
                }
            }
            insertHistory(c, incident.getId(), incident.getStatus().toDb(), to.toDb(), userId, note);

            // "verified" and "fake" decisions are saved as labels, so the AI model can be retrained on them
            if (to == Status.VERIFIED || to == Status.FAKE) {
                String sql = "INSERT INTO label_feedback (message_id, old_category, new_category, verdict, coordinator_id) "
                        + "SELECT m.id, COALESCE(p.category, ?), ?, ?, ? FROM incident_messages im "
                        + "JOIN messages m ON m.id = im.message_id LEFT JOIN predictions p ON p.message_id = m.id "
                        + "WHERE im.incident_id = ? ORDER BY m.id LIMIT 1";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, incident.getCategory());
                    ps.setString(2, incident.getCategory());
                    ps.setString(3, to.toDb());
                    ps.setInt(4, userId);
                    ps.setInt(5, incident.getId());
                    ps.executeUpdate();
                }
            }
            c.commit();
            incident.setStatus(to);
            incident.setVersion(incident.getVersion() + 1);
        } catch (SQLException | InvalidStatusException e) {
            c.rollback();   // undo everything from this transaction
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    /**
     * Assigns a team in one transaction. The UPDATE only works while the incident is still VERIFIED,
     * so if two people click at the same time only one succeeds.
     */
    public void assignTeam(Incident incident, Team team, int userId, int etaMinutes) throws SQLException, AlreadyAssignedException {
        Connection c = ConnectionManager.get();
        c.setAutoCommit(false);
        try {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE incidents SET status = 'assigned', version = version + 1 WHERE id = ? AND status = 'verified'")) {
                ps.setInt(1, incident.getId());
                if (ps.executeUpdate() == 0) {
                    throw new AlreadyAssignedException(incident.getId());
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO assignments (incident_id, team_id, assigned_by, eta_minutes) VALUES (?, ?, ?, ?)")) {
                ps.setInt(1, incident.getId());
                ps.setInt(2, team.getId());
                ps.setInt(3, userId);
                ps.setInt(4, etaMinutes);
                ps.executeUpdate();
            }
            insertHistory(c, incident.getId(), "verified", "assigned", userId,
                    "Assigned to " + team.getName() + ", ETA " + etaMinutes + " min");
            c.commit();
            incident.setStatus(Status.ASSIGNED);
            incident.setVersion(incident.getVersion() + 1);
        } catch (SQLException | AlreadyAssignedException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    private void insertHistory(Connection c, int incidentId, String from, String to, int userId, String note) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO status_history (incident_id, from_status, to_status, changed_by, note) VALUES (?, ?, ?, ?, ?)")) {
            ps.setInt(1, incidentId);
            ps.setString(2, from);
            ps.setString(3, to);
            ps.setInt(4, userId);
            ps.setString(5, note == null || note.isBlank() ? null : note);
            ps.executeUpdate();
        }
    }
}
