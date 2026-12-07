package sahayog.db;

import sahayog.exceptions.InsufficientStockException;
import sahayog.model.Supply;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SupplyRepository implements Repository<Supply> {

    @Override
    public List<Supply> findAll() throws SQLException {
        List<Supply> list = new ArrayList<>();
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement("SELECT * FROM supplies ORDER BY item_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    @Override
    public Optional<Supply> findById(int id) throws SQLException {
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement("SELECT * FROM supplies WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Adds stock (e.g. a donation arrived). Positive quantity in the movements table. */
    public void addStock(Supply supply, int quantity, int userId, String note) throws SQLException {
        supply.add(quantity);   // checks quantity > 0
        saveMovement(supply, quantity, userId, note);
    }

    /** Takes stock out (sent to the field). Negative quantity in the movements table. */
    public void useStock(Supply supply, int quantity, int userId, String note) throws SQLException, InsufficientStockException {
        supply.deduct(quantity);   // checks we have enough before touching the database
        saveMovement(supply, -quantity, userId, note);
    }

    /** Updates the stock and writes a movement row in one transaction: both happen or neither does. */
    private void saveMovement(Supply supply, int change, int userId, String note) throws SQLException {
        Connection c = ConnectionManager.get();
        c.setAutoCommit(false);
        try {
            try (PreparedStatement ps = c.prepareStatement("UPDATE supplies SET stock = stock + ? WHERE id = ?")) {
                ps.setInt(1, change);
                ps.setInt(2, supply.getId());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO supply_movements (supply_id, quantity, moved_by, note) VALUES (?, ?, ?, ?)")) {
                ps.setInt(1, supply.getId());
                ps.setInt(2, change);
                ps.setInt(3, userId);
                ps.setString(4, note);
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

    private Supply map(ResultSet rs) throws SQLException {
        return new Supply(rs.getInt("id"), rs.getString("item_name"), rs.getString("unit"),
                rs.getInt("stock"), rs.getInt("low_threshold"));
    }
}
