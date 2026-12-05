package sahayog.service;

import sahayog.db.ConnectionManager;
import sahayog.exceptions.AlreadyAssignedException;
import sahayog.model.Incident;
import sahayog.model.Status;
import sahayog.model.Team;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class AssignmentService {

    /**
     * Assigns a team inside one transaction.
     * The UPDATE only works if the incident is still VERIFIED, so if two coordinators click at the
     * same time only one of them succeeds. The other gets AlreadyAssignedException.
     */
    public void assign(Incident incident, Team team, int userId, int etaMinutes) throws SQLException, AlreadyAssignedException {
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
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO status_history (incident_id, from_status, to_status, changed_by, note) VALUES (?, 'verified', 'assigned', ?, ?)")) {
                ps.setInt(1, incident.getId());
                ps.setInt(2, userId);
                ps.setString(3, "Assigned to " + team.getName() + ", ETA " + etaMinutes + " min");
                ps.executeUpdate();
            }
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
}
