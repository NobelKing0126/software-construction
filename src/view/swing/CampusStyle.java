package view.swing;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;

import static javax.swing.BorderFactory.*;

// Temurin 8u504. Only the illustration regions of the two approved designs are painted.
final class CampusStyle {
    static final Color TEAL = new Color(0x00796F), MINT = new Color(0xE0F4F1);
    static final Color INK = new Color(0x0B1929), MUTED = new Color(0x536373);
    static final Color LINE = new Color(0xCBD6E0), BG = new Color(0xF2F6F9);
    static final Color RED = new Color(0xBA403F), WHITE = Color.WHITE;
    private static final BufferedImage CAMPUS = art("campus.png"), ROOMS = art("rooms.png");
    static final ImageIcon LOGO = icon(CAMPUS, 879, 139, 94, 93, 44, 44);
    static final ImageIcon LOGIN_LOGO = icon(CAMPUS, 878, 138, 96, 95, 62, 62);
    static final ImageIcon ACCOUNT = icon(CAMPUS, 900, 470, 39, 42, 24, 26);
    static final ImageIcon LOCK = icon(CAMPUS, 900, 625, 39, 42, 24, 26);
    static final ImageIcon SKYLINE = icon(ROOMS, 727, 98, 786, 111, 502, 71);
    static final ImageIcon USER = icon(ROOMS, 1157, 19, 55, 55, 36, 36);
    static final ImageIcon EXIT = icon(ROOMS, 1375, 28, 37, 31, 21, 18);
    static final ImageIcon PIN = icon(ROOMS, 980, 385, 27, 30, 16, 18);
    static final ImageIcon CALENDAR = icon(ROOMS, 1430, 506, 32, 33, 20, 20);
    private static final ImageIcon[] TYPES = {
            icon(ROOMS, 84, 368, 160, 99, 110, 68),
            icon(ROOMS, 74, 495, 170, 92, 114, 62),
            icon(ROOMS, 64, 605, 181, 98, 114, 62),
            icon(ROOMS, 64, 731, 181, 100, 114, 63),
            icon(ROOMS, 64, 856, 181, 103, 114, 65)
    };

    private CampusStyle() { }

    private static BufferedImage art(String name) {
        URL url = CampusStyle.class.getResource("art/" + name);
        try {
            return url != null ? ImageIO.read(url) : ImageIO.read(new File("src/view/swing/art", name));
        } catch (IOException missing) {
            return null; // A classes-only distribution can still display the forms.
        }
    }

    private static ImageIcon icon(BufferedImage source, int x, int y, int w, int h, int width, int height) {
        if (source == null) return null;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(source, 0, 0, width, height, x, y, x + w, y + h, null);
        g.dispose();
        return new ImageIcon(image);
    }

    static ImageIcon roomIcon(String description) {
        if (description.matches(".*(实验|机房|电脑).*")) return TYPES[1];
        if (description.matches(".*(教室|教学|讲堂).*")) return TYPES[2];
        if (description.matches(".*(球|体育|运动).*")) return TYPES[3];
        if (description.contains("会议")) return TYPES[4];
        return TYPES[0];
    }

    static JLabel illustration() {
        return new JLabel(icon(CAMPUS, 0, 0, 790, 1024, 514, 666));
    }

    static Font font(int size, boolean bold) {
        return new Font("Microsoft YaHei UI", bold ? Font.BOLD : Font.PLAIN, size);
    }

    static JPanel surface(Color color) {
        JPanel surface = new JPanel(new BorderLayout()) {
            public void paint(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                super.paint(g);
                g.dispose();
            }
        };
        surface.setBackground(color);
        return surface;
    }

    static JLabel label(String text, int size, boolean bold) {
        JLabel label = new JLabel(text);
        label.setFont(font(size, bold));
        label.setForeground(INK);
        label.putClientProperty("html.disable", true);
        return label;
    }

    static JPanel panel(LayoutManager layout, Component... children) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        for (Component child : children) panel.add(child);
        return panel;
    }

    static JPanel row(Component... children) {
        return panel(new FlowLayout(FlowLayout.LEFT, 10, 0), children);
    }

    static JSeparator separator() {
        JSeparator separator = new JSeparator();
        separator.setForeground(LINE);
        return separator;
    }

    static JPanel stack() {
        JPanel p = panel(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    static void line(JPanel stack, JComponent item, int height, int gap) {
        if (gap > 0) stack.add(Box.createVerticalStrut(gap));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        item.setPreferredSize(new Dimension(40, height));
        item.setMinimumSize(new Dimension(0, height));
        stack.add(item);
    }

    static JPanel card() {
        JPanel p = new JPanel(new BorderLayout(0, 16)) {
            protected void paintComponent(Graphics g) {
                rounded(g, this, WHITE, 16);
            }
        };
        p.setOpaque(false);
        p.setBorder(createCompoundBorder(new Outline(LINE, 16), createEmptyBorder(20, 20, 20, 20)));
        return p;
    }

    static JScrollPane scroll(Component body) {
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(createEmptyBorder());
        scroll.getViewport().setBackground(WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        scroll.setMinimumSize(new Dimension(0, 0));
        return scroll;
    }

    static JButton button(String text, Runnable action) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Color fill = getBackground();
                if (getModel().isPressed()) fill = fill.darker();
                else if (getModel().isRollover()) fill = TEAL.equals(fill) ? TEAL.darker() : MINT;
                rounded(g, this, fill, 12);
                super.paintComponent(g);
            }
        };
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBackground(WHITE);
        b.setForeground(TEAL);
        b.setFont(font(16, true));
        b.setBorder(createCompoundBorder(new Outline(TEAL, 12), createEmptyBorder(7, 18, 7, 18)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(event -> action.run());
        return b;
    }

    static JButton primary(String text, Runnable action) {
        JButton b = button(text, action);
        b.setBackground(TEAL);
        b.setForeground(WHITE);
        b.setFont(font(18, true));
        b.setPreferredSize(new Dimension(165, 48));
        return b;
    }

    static JButton link(String text, Runnable action) {
        JButton b = button(text, action);
        b.setBorder(createEmptyBorder(6, 8, 6, 8));
        return b;
    }

    static <T extends JTextComponent> T input(T field, String hint) {
        field.setFont(font(16, false));
        field.setForeground(INK);
        field.setCaretColor(TEAL);
        field.setSelectionColor(MINT);
        field.setSelectedTextColor(INK);
        field.setBorder(createCompoundBorder(new Outline(new Color(0xA3AFBF), 10),
                createEmptyBorder(6, 11, 6, 11)));
        field.getAccessibleContext().setAccessibleName(hint);
        field.setToolTipText(hint);
        return field;
    }

    static JTextField field(String hint) {
        return input(new JTextField() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getDocument().getLength() == 0 && !hasFocus()) {
                    g.setColor(MUTED);
                    g.drawString(getAccessibleContext().getAccessibleName(), getInsets().left,
                            (getHeight() + g.getFontMetrics().getAscent()) / 2 - 2);
                }
            }
        }, hint);
    }

    static JTextArea area(String hint) {
        JTextArea area = input(new JTextArea(), hint);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    static JComboBox<String> choices(String... options) {
        JComboBox<String> box = new JComboBox<>(options);
        box.setFont(font(15, false));
        box.setBackground(WHITE);
        box.setForeground(INK);
        box.setPreferredSize(new Dimension(120, 38));
        box.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setStroke(new BasicStroke(1.8f));
                        g.setColor(INK);
                        int x = getWidth() / 2, y = getHeight() / 2;
                        g.drawPolyline(new int[]{x - 6, x, x + 6}, new int[]{y - 3, y + 3, y - 3}, 3);
                        g.dispose();
                    }
                };
                arrow.setOpaque(false);
                arrow.setBorderPainted(false);
                return arrow;
            }
        });
        box.setBorder(createCompoundBorder(new Outline(LINE, 10), createEmptyBorder(0, 9, 0, 7)));
        return box;
    }

    private static void rounded(Graphics graphics, Component c, Color fill, int arc) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(fill);
        g.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), arc, arc);
        g.dispose();
    }

    private static final class Outline extends AbstractBorder {
        private final Color color;
        private final int arc;

        Outline(Color color, int arc) {
            this.color = color;
            this.arc = arc;
        }

        public void paintBorder(Component c, Graphics graphics, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(c.hasFocus() ? TEAL : color);
            g.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            g.dispose();
        }
    }
}
