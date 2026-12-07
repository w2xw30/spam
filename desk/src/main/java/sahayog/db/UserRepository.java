package sahayog.db;

import org.mindrot.jbcrypt.BCrypt;
import sahayog.model.User;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UserRepository {

    /** Checks email + password. Only admins and coordinators may use the Admin Desk. */
    public Optional<User> login(String email, String password) throws SQLException {
        String sql = "SELECT * FROM users WHERE email = ? AND is_active = 1 AND role IN ('admin','coordinator')";
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                // PHP's password_hash() writes "$2y$", jBCrypt expects "$2a$". It is the same algorithm.
                String hash = rs.getString("password_hash");
                if (hash.startsWith("$2y$")) {
                    hash = "$2a$" + hash.substring(4);
                }
                if (!BCrypt.checkpw(password, hash)) {
                    return Optional.empty();
                }
                return Optional.of(new User(rs.getInt("id"), rs.getString("name"), rs.getString("email"), rs.getString("role")));
            }
        }
    }

    /** Writes to the same audit log the website uses, so the admin can see who did what. */
    public void logAction(int userId, String action, String entity, int entityId) throws SQLException {
        String sql = "INSERT INTO audit_log (user_id, action, entity, entity_id, ip) VALUES (?, ?, ?, ?, 'admin-desk')";
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, action);
            ps.setString(3, entity);
            ps.setInt(4, entityId);
            ps.executeUpdate();
        }
    }
}
