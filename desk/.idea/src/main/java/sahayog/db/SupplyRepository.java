package sahayog.db;

import sahayog.model.Supply;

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
            while (rs.next()) list.add(map(rs));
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

    /** Adds a new item, or adds stock to an item that already exists (used by the CSV import). */
    public void addOrIncrease(String item, String unit, int quantity, int lowThreshold) throws SQLException {
        String sql = "INSERT INTO supplies (item_name, unit, stock, low_threshold) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE stock = stock + VALUES(stock), low_threshold = VALUES(low_threshold)";
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql)) {
            ps.setString(1, item);
            ps.setString(2, unit);
            ps.setInt(3, quantity);
            ps.setInt(4, lowThreshold);
            ps.executeUpdate();
        }
    }

    /** Recent stock movements for the supplies screen. */
    public List<String[]> recentMovements(int limit) throws SQLException {
        String sql = "SELECT sm.moved_at, s.item_name, sm.quantity, s.unit, sm.incident_id, u.name, sm.note "
                + "FROM supply_movements sm JOIN supplies s ON s.id = sm.supply_id LEFT JOIN users u ON u.id = sm.moved_by "
                + "ORDER BY sm.moved_at DESC, sm.id DESC LIMIT ?";
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement ps = ConnectionManager.get().prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int qty = rs.getInt("quantity");
                    rows.add(new String[]{
                            rs.getTimestamp("moved_at").toLocalDateTime().toString().replace('T', ' ').substring(0, 16),
                            rs.getString("item_name"),
                            (qty > 0 ? "+" : "") + qty + " " + rs.getString("unit"),
                            rs.getObject("incident_id") == null ? "" : String.format("SHY-%06d", rs.getInt("incident_id")),
                            rs.getString("name") == null ? "" : rs.getString("name"),
                            rs.getString("note") == null ? "" : rs.getString("note")});
                }
            }
        }
        return rows;
    }

    private Supply map(ResultSet rs) throws SQLException {
        return new Supply(rs.getInt("id"), rs.getString("item_name"), rs.getString("unit"),
                rs.getInt("stock"), rs.getInt("low_threshold"));
    }
}
