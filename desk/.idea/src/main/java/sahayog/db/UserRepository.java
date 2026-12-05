package sahayog.db;

import org.mindrot.jbcrypt.BCrypt;
import sahayog.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserRepository implements Repository<User> {

    /** Checks email + password. Only staff roles may use the Relief Desk. */
    public Optional<User> login(String email, String password) throws SQLException {
        String sql = "SELECT * FROM users WHERE email = ? AND is_active = 1 AND role IN ('coordinator','operator','admin')";
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                // PHP writes "$2y$", jBCrypt reads "$2a$" - same algorithm
                String hash = rs.getString("password_hash");
                if (hash.startsWith("$2y$")) {
                    hash = "$2a$" + hash.substring(4);
                }
                if (!BCrypt.checkpw(password, hash)) return Optional.empty();
                return Optional.of(map(rs));
            }
        }
    }

    public void logAction(int userId, String action, String entity, int entityId) throws SQLException {
        String sql = "INSERT INTO audit_log (user_id, action, entity, entity_id, ip) VALUES (?, ?, ?, ?, 'relief-desk')";
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, action);
            ps.setString(3, entity);
            ps.setInt(4, entityId);
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<User> findById(int id) throws SQLException {
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement("SELECT * FROM users WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<User> findAll() throws SQLException {
        List<User> list = new ArrayList<>();
        Connection c = ConnectionManager.get();
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM users ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("id"), rs.getString("name"), rs.getString("email"), rs.getString("role"));
    }
}
