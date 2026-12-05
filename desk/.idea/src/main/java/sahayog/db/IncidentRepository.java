package sahayog.db;

import sahayog.exceptions.InvalidStatusException;
import sahayog.model.Incident;
import sahayog.model.MessageInfo;
import sahayog.model.Status;
import sahayog.model.StatusChange;
import sahayog.model.Urgency;
import sahayog.trust.SignalResult;
import sahayog.trust.TrustContext;
import sahayog.trust.TrustScorer;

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
        return query(SELECT + "WHERE i.status NOT IN ('resolved','fake') ORDER BY i.created_at");
    }

    /** Every incident except fake ones, for the situation report. */
    public List<Incident> findAllForReport() throws SQLException {
        return query(SELECT + "WHERE i.status <> 'fake'");
    }

    @Override
    public Optional<Incident> findById(int id) throws SQLException {
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(SELECT + "WHERE i.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Incident incident = map(rs);
                loadHistory(incident);
                return Optional.of(incident);
            }
        }
    }

    private List<Incident> query(String sql) throws SQLException {
        List<Incident> list = new ArrayList<>();
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    private Incident map(ResultSet rs) throws SQLException {
        Incident i = new Incident(rs.getInt("id"), rs.getString("category"), Urgency.fromDb(rs.getString("urgency")),
                Status.fromDb(rs.getString("status")), rs.getString("summary"));
        i.setPeopleCount(rs.getInt("people_count"));   // set before needs: requests use the people count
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

    public List<MessageInfo> findMessages(int incidentId) throws SQLException {
        String sql = "SELECT m.*, u.name AS reporter, p.category AS predicted, p.confidence FROM messages m "
                + "JOIN incident_messages im ON im.message_id = m.id "
                + "LEFT JOIN users u ON u.id = m.reporter_id LEFT JOIN predictions p ON p.message_id = m.id "
                + "WHERE im.incident_id = ? AND m.hidden = 0 ORDER BY m.received_at";
        List<MessageInfo> list = new ArrayList<>();
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql)) {
            ps.setInt(1, incidentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    List<String> contact = new ArrayList<>();
                    if (rs.getString("reporter") != null) contact.add(rs.getString("reporter"));
                    if (rs.getString("contact_name") != null) contact.add("for " + rs.getString("contact_name"));
                    if (rs.getString("contact_phone") != null) contact.add(rs.getString("contact_phone"));
                    list.add(new MessageInfo(rs.getString("raw_text"), rs.getString("channel"), String.join(" · ", contact),
                            rs.getString("predicted"), rs.getDouble("confidence"), rs.getTimestamp("received_at").toLocalDateTime()));
                }
            }
        }
        return list;
    }

    public List<SignalResult> findTrustSignals(int incidentId) throws SQLException {
        List<SignalResult> list = new ArrayList<>();
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(
                "SELECT * FROM trust_signals WHERE incident_id = ? ORDER BY points DESC")) {
            ps.setInt(1, incidentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new SignalResult(rs.getString("signal_name"), rs.getInt("points"), rs.getString("reason")));
                }
            }
        }
        return list;
    }

    /**
     * Changes the status. Checks the rule in Status first, then uses the version column so that
     * two people cannot overwrite each other's change (optimistic locking).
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

            // verified / fake decisions become training labels for the next model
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
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    static void insertHistory(Connection c, int incidentId, String from, String to, int userId, String note) throws SQLException {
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

    /** Collects everything the trust signals need from the database. */
    public TrustContext loadTrustContext(int incidentId) throws SQLException {
        Connection c = ConnectionManager.get();
        TrustContext ctx = new TrustContext();

        String sql = "SELECT i.category, i.report_count, i.place_id, p.district FROM incidents i "
                + "LEFT JOIN places p ON p.id = i.place_id WHERE i.id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, incidentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return ctx;
                ctx.category = rs.getString("category");
                ctx.reportCount = rs.getInt("report_count");
                ctx.hasLocation = rs.getObject("place_id") != null;
                if (ctx.hasLocation) {
                    ctx.inDisasterZone = isActiveZone(c, rs.getString("district"));
                }
            }
        }

        Integer reporterId = null;
        sql = "SELECT m.raw_text, m.reporter_id, m.photo_hash, DATEDIFF(NOW(), m.photo_taken_at) AS photo_age "
                + "FROM messages m JOIN incident_messages im ON im.message_id = m.id WHERE im.incident_id = ? ORDER BY m.id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, incidentId);
            try (ResultSet rs = ps.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    ctx.messageTexts.add(rs.getString("raw_text"));
                    if (first && rs.getObject("reporter_id") != null) reporterId = rs.getInt("reporter_id");
                    first = false;
                    if (rs.getString("photo_hash") != null) {
                        ctx.photoReused = ctx.photoReused || photoUsedElsewhere(c, rs.getString("photo_hash"), incidentId);
                        if (rs.getObject("photo_age") != null && ctx.photoAgeDays < 0) ctx.photoAgeDays = rs.getInt("photo_age");
                    }
                }
            }
        }

        if (reporterId != null) {
            ctx.hasAccount = true;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT email_verified, DATEDIFF(NOW(), created_at) AS age FROM users WHERE id = ?")) {
                ps.setInt(1, reporterId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        ctx.emailVerified = rs.getBoolean("email_verified");
                        ctx.accountAgeDays = rs.getInt("age");
                    }
                }
            }
            sql = "SELECT SUM(i.status IN ('verified','assigned','on_the_way','resolved')) AS good, SUM(i.status = 'fake') AS bad "
                    + "FROM incidents i WHERE i.id <> ? AND i.id IN (SELECT im.incident_id FROM incident_messages im "
                    + "JOIN messages m ON m.id = im.message_id WHERE m.reporter_id = ?)";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, incidentId);
                ps.setInt(2, reporterId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        ctx.verifiedBefore = rs.getInt("good");
                        ctx.fakeBefore = rs.getInt("bad");
                    }
                }
            }
        }

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT SUM(result = 'confirmed') AS yes, SUM(result = 'not_found') AS no FROM confirmations WHERE incident_id = ?")) {
            ps.setInt(1, incidentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ctx.confirmed = rs.getInt("yes");
                    ctx.notFound = rs.getInt("no");
                }
            }
        }
        return ctx;
    }

    private boolean isActiveZone(Connection c, String district) throws SQLException {
        String sql = "SELECT COUNT(*) FROM disaster_zones WHERE district = ? AND active_from <= CURDATE() "
                + "AND (active_to IS NULL OR active_to >= CURDATE())";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, district);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean photoUsedElsewhere(Connection c, String hash, int incidentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM messages m JOIN incident_messages im ON im.message_id = m.id "
                + "WHERE m.photo_hash = ? AND im.incident_id <> ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setInt(2, incidentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** Saves a new trust score and its reasons in one transaction. */
    public void saveTrust(int incidentId, TrustScorer.Result result) throws SQLException {
        Connection c = ConnectionManager.get();
        c.setAutoCommit(false);
        try {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM trust_signals WHERE incident_id = ?")) {
                ps.setInt(1, incidentId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO trust_signals (incident_id, signal_name, points, reason) VALUES (?, ?, ?, ?)")) {
                for (SignalResult s : result.getSignals()) {
                    ps.setInt(1, incidentId);
                    ps.setString(2, s.getName());
                    ps.setInt(3, s.getPoints());
                    ps.setString(4, s.getReason());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE incidents SET trust_score = ? WHERE id = ?")) {
                ps.setInt(1, result.getScore());
                ps.setInt(2, incidentId);
                ps.executeUpdate();
            }
            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }
}
