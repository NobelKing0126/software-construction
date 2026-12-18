package view.swing;

import enums.ReserveStatus;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static view.swing.CampusStyle.*;

final class CampusTable extends JTable {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    CampusTable() {
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 1));
        setGridColor(LINE);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setSelectionBackground(MINT);
        setSelectionForeground(INK);
        setForeground(INK);
        setFont(font(15, false));
        setRowHeight(50);
        setFillsViewportHeight(true);
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setPreferredSize(new Dimension(0, 42));
        DefaultTableCellRenderer header = new DefaultTableCellRenderer() {
            public Font getFont() { return font(16, true); }
        };
        header.setHorizontalAlignment(SwingConstants.CENTER);
        header.setBackground(new Color(0xE7EDF2));
        header.setForeground(INK);
        getTableHeader().setDefaultRenderer(header);
        setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean selected, boolean focus, int row, int column) {
                putClientProperty("html.disable", true);
                super.getTableCellRendererComponent(table, value, selected, false, row, column);
                setHorizontalAlignment(CENTER);
                setToolTipText(value == null ? null : value.toString());
                setBorder(BorderFactory.createMatteBorder(0, selected && column == 0 ? 4 : 0, 1, 0,
                        selected && column == 0 ? TEAL : LINE));
                if (value instanceof ReserveStatus) {
                    JPanel p = panel(new GridBagLayout(), badge((ReserveStatus) value));
                    p.setOpaque(true);
                    p.setBackground(getBackground());
                    p.setBorder(getBorder());
                    return p;
                }
                if (value instanceof String && ((String) value).contains("\n")) {
                    JPanel p = panel(new GridLayout(2, 1));
                    p.setOpaque(true);
                    p.setBorder(getBorder());
                    p.setBackground(getBackground());
                    for (String part : value.toString().split("\n", 2)) {
                        JLabel text = label(part, 15, false);
                        text.setHorizontalAlignment(CENTER);
                        p.add(text);
                    }
                    return p;
                }
                return this;
            }
        });
    }

    public boolean isCellEditable(int row, int column) {
        return false;
    }

    void columns(String... names) {
        setModel(new DefaultTableModel(names, 0));
    }

    void append(Object... values) {
        ((DefaultTableModel) getModel()).addRow(values);
    }

    static String date(LocalDateTime time) {
        return time == null ? "—" : time.format(DATE);
    }

    static String shortId(String id) {
        return id.length() <= 10 ? id : id.substring(0, 8) + "…";
    }

    static String display(ReserveStatus status) {
        switch (status) {
            case PENDING: return "待审核";
            case PASS: return "已通过";
            case REJECT: return "已驳回";
            default: return "已取消";
        }
    }

    static JLabel badge(ReserveStatus status) {
        JLabel badge = label(display(status), 14, false);
        badge.setOpaque(true);
        badge.setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
        switch (status) {
            case PENDING:
                badge.setBackground(new Color(0xFFF0CF));
                badge.setForeground(new Color(0x964600));
                break;
            case PASS: badge.setBackground(MINT); badge.setForeground(TEAL); break;
            case REJECT: badge.setBackground(new Color(0xFFE6E2)); badge.setForeground(RED); break;
            default: badge.setBackground(BG); badge.setForeground(MUTED);
        }
        return badge;
    }
}
