package sahayog.ui;

import sahayog.model.Status;
import sahayog.model.Urgency;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

/** Shared look: fonts, colours and small helpers, so every screen looks the same. */
public final class Ui {
    public static final Color INK = new Color(0x1c1c1c);
    public static final Color MUTED = new Color(0x6b6b6b);
    public static final Color LINE = new Color(0xe4e4e1);
    public static final Color SOFT = new Color(0xf6f6f4);
    public static final Color CRITICAL = new Color(0xb4231b);
    public static final Color HIGH = new Color(0xc25a0a);
    public static final Color MEDIUM = new Color(0x8a6d00);
    public static final Color GOOD = new Color(0x1f7a45);

    public static final Font BASE = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font BOLD = BASE.deriveFont(Font.BOLD);
    public static final Font TITLE = BASE.deriveFont(Font.BOLD, 18f);
    public static final Font SMALL = BASE.deriveFont(12f);

    private Ui() {
    }

    public static void applyDefaults() {
        UIManager.put("defaultFont", BASE);
        UIManager.put("Component.arc", 6);
        UIManager.put("Button.arc", 6);
        UIManager.put("TextComponent.arc", 6);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", LINE);
        UIManager.put("Table.rowHeight", 28);
        UIManager.put("TableHeader.background", SOFT);
        UIManager.put("TabbedPane.showTabSeparators", false);
        UIManager.put("TabbedPane.tabHeight", 36);
    }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(TITLE);
        label.setForeground(INK);
        return label;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SMALL);
        label.setForeground(MUTED);
        return label;
    }

    public static JLabel bold(String text) {
        JLabel label = new JLabel(text);
        label.setFont(BOLD);
        return label;
    }

    public static <T extends JComponent> T pad(T component, int size) {
        component.setBorder(BorderFactory.createEmptyBorder(size, size, size, size));
        return component;
    }

    public static Color urgencyColour(Urgency u) {
        switch (u) {
            case CRITICAL: return CRITICAL;
            case HIGH:     return HIGH;
            case MEDIUM:   return MEDIUM;
            default:       return MUTED;
        }
    }

    public static Color trustColour(int score) {
        if (score >= 65) return GOOD;
        if (score >= 40) return MEDIUM;
        return CRITICAL;
    }

    public static String label(String dbValue) {
        if (dbValue == null || dbValue.isEmpty()) return "";
        String text = dbValue.replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Sahayog", JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Sahayog", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Table cell that colours urgency, status and trust values. */
    public static class ColourRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int col) {
            Component c = super.getTableCellRendererComponent(table, value, selected, focus, row, col);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            if (selected) return c;
            setForeground(INK);
            setFont(BASE);
            if (value instanceof Urgency) {
                setText(((Urgency) value).label());
                setForeground(urgencyColour((Urgency) value));
                setFont(BOLD);
            } else if (value instanceof Status) {
                setText(((Status) value).label());
            } else if (value instanceof TrustValue) {
                setForeground(trustColour(((TrustValue) value).score));
                setFont(BOLD);
            }
            return c;
        }
    }

    /** Wrapper so the renderer knows a number is a trust score. */
    public static class TrustValue implements Comparable<TrustValue> {
        final int score;

        public TrustValue(int score) {
            this.score = score;
        }

        @Override
        public int compareTo(TrustValue o) {
            return Integer.compare(score, o.score);
        }

        @Override
        public String toString() {
            return String.valueOf(score);
        }
    }
}
