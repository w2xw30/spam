package sahayog.service;

import sahayog.db.ConnectionManager;
import sahayog.exceptions.InsufficientStockException;
import sahayog.model.Supply;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

public class InventoryService {

    /**
     * Sends several supplies to an incident. All or nothing: if one item does not have enough
     * stock, the whole transaction is rolled back and nothing is taken.
     */
    public void sendSupplies(int incidentId, Map<Supply, Integer> items, int userId) throws SQLException, InsufficientStockException {
        Connection c = ConnectionManager.get();
        c.setAutoCommit(false);
        try {
            for (Map.Entry<Supply, Integer> entry : items.entrySet()) {
                Supply supply = entry.getKey();
                int qty = entry.getValue();
                if (qty <= 0) continue;

                // "AND stock >= ?" makes the database refuse to go below zero
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE supplies SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
                    ps.setInt(1, qty);
                    ps.setInt(2, supply.getId());
                    ps.setInt(3, qty);
                    if (ps.executeUpdate() == 0) {
                        throw new InsufficientStockException(supply.getItemName(), qty, currentStock(c, supply.getId()));
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO supply_movements (supply_id, incident_id, quantity, moved_by, note) VALUES (?, ?, ?, ?, 'Sent to incident')")) {
                    ps.setInt(1, supply.getId());
                    ps.setInt(2, incidentId);
                    ps.setInt(3, -qty);
                    ps.setInt(4, userId);
                    ps.executeUpdate();
                }
            }
            c.commit();
        } catch (SQLException | InsufficientStockException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    public void receiveStock(Supply supply, int quantity, int userId, String note) throws SQLException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be more than 0");
        }
        Connection c = ConnectionManager.get();
        c.setAutoCommit(false);
        try {
            try (PreparedStatement ps = c.prepareStatement("UPDATE supplies SET stock = stock + ? WHERE id = ?")) {
                ps.setInt(1, quantity);
                ps.setInt(2, supply.getId());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO supply_movements (supply_id, quantity, moved_by, note) VALUES (?, ?, ?, ?)")) {
                ps.setInt(1, supply.getId());
                ps.setInt(2, quantity);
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

    private int currentStock(Connection c, int supplyId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT stock FROM supplies WHERE id = ?")) {
            ps.setInt(1, supplyId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
