package sahayog.db;

import sahayog.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Keeps one shared database connection for the whole app (singleton). */
public class ConnectionManager {
    private static Connection connection;

    private ConnectionManager() {
    }

    public static synchronized Connection get() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            connection = DriverManager.getConnection(
                    AppConfig.get("db.url"), AppConfig.get("db.user"), AppConfig.get("db.password"));
        }
        return connection;
    }

    public static synchronized void close() {
        try {
            if (connection != null) connection.close();
        } catch (SQLException ignored) {
            // closing anyway
        }
    }
}
