package sahayog.db;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Generic data access interface. Each table has its own repository class (single responsibility). */
public interface Repository<T> {
    Optional<T> findById(int id) throws SQLException;

    List<T> findAll() throws SQLException;
}
