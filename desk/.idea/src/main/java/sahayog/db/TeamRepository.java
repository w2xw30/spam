package sahayog.db;

import sahayog.model.Team;
import sahayog.model.Volunteer;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class TeamRepository implements Repository<Team> {

    private static final String SELECT =
            "SELECT t.*, p.name AS base_name, p.lat, p.lng, "
            + "(SELECT COUNT(*) FROM assignments a WHERE a.team_id = t.id AND a.completed_at IS NULL) AS active "
            + "FROM teams t LEFT JOIN places p ON p.id = t.base_place_id ";

    @Override
    public List<Team> findAll() throws SQLException {
        Map<Integer, Team> teams = new HashMap<>();
        List<Team> list = new ArrayList<>();
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(SELECT + "ORDER BY t.name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Team t = map(rs);
                teams.put(t.getId(), t);
                list.add(t);
            }
        }
        // add members to each team
        String sql = "SELECT tm.team_id, u.id, u.name, u.phone FROM team_members tm JOIN users u ON u.id = tm.user_id";
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Team t = teams.get(rs.getInt("team_id"));
                if (t != null) t.addMember(new Volunteer(rs.getInt("id"), rs.getString("name"), rs.getString("phone")));
            }
        }
        return list;
    }

    @Override
    public Optional<Team> findById(int id) throws SQLException {
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(SELECT + "WHERE t.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public void setAvailable(int teamId, boolean available) throws SQLException {
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement("UPDATE teams SET is_available = ? WHERE id = ?")) {
            ps.setBoolean(1, available);
            ps.setInt(2, teamId);
            ps.executeUpdate();
        }
    }

    private Team map(ResultSet rs) throws SQLException {
        Team t = new Team(rs.getInt("id"), rs.getString("name"), rs.getString("skills"), rs.getBoolean("is_available"));
        t.setBase(rs.getString("base_name"), rs.getDouble("lat"), rs.getDouble("lng"));
        t.setActiveAssignments(rs.getInt("active"));
        return t;
    }
}
