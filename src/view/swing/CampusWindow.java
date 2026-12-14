package view.swing;

import common.Result;
import entity.User;
import enums.UserRole;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import static javax.swing.BorderFactory.*;
import static view.swing.CampusStyle.*;

final class CampusWindow extends JFrame {
    final User user;
    final boolean admin;
    private final JPanel content = panel(new BorderLayout(0, 10));
    private final JPanel navigation = panel(new GridLayout(1, 0, 5, 0));
    private final JLabel heading = label("", 29, true);
    private final JLabel status = label(" ", 14, false);
    private JButton active;

    CampusWindow(User user) {
        super("校园资源预约系统 - " + user.getUsername());
        this.user = user;
        admin = user.getRole() == UserRole.ADMIN;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        if (LOGO != null) setIconImage(LOGO.getImage());
        setContentPane(surface(BG));
        add(header(), BorderLayout.NORTH);
        JPanel page = panel(new BorderLayout(0, 10));
        page.setBorder(createEmptyBorder(8, 22, 5, 22));
        JPanel banner = panel(new BorderLayout());
        banner.add(heading, BorderLayout.WEST);
        banner.add(new JLabel(SKYLINE), BorderLayout.EAST);
        banner.setPreferredSize(new Dimension(0, 76));
        page.add(banner, BorderLayout.NORTH);
        page.add(content);
        page.add(status, BorderLayout.SOUTH);
        add(page);
        ResourceView resources = new ResourceView(this);
        BookingView bookings = new BookingView(this);
        tab(admin ? "资源管理" : "资源查看", admin ? "资源管理" : "可预约资源", resources, resources::load);
        tab(admin ? "预约审核" : "我的预约", admin ? "预约审核" : "我的预约", bookings, bookings::load);
        if (admin) {
            ReportsView logs = new ReportsView(this, false);
            ReportsView stats = new ReportsView(this, true);
            tab("操作日志", "操作日志", logs, logs::load);
            tab("预约统计", "预约统计", stats, stats::load);
        }
        setMinimumSize(new Dimension(1060, 718));
        setSize(1140, Math.min(810, GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds().height));
        setLocationRelativeTo(null);
        ((JButton) navigation.getComponent(0)).doClick(0);
    }

    private JPanel header() {
        JPanel bar = new JPanel(new BorderLayout(18, 0));
        bar.setPreferredSize(new Dimension(0, 70));
        bar.setBackground(WHITE);
        bar.setBorder(createCompoundBorder(createMatteBorder(0, 0, 1, 0, LINE), createEmptyBorder(0, 24, 0, 16)));
        JLabel brand = label("校园资源预约系统", 23, true);
        brand.setIcon(LOGO);
        brand.setIconTextGap(10);
        bar.add(brand, BorderLayout.WEST);
        bar.add(panel(new GridBagLayout(), navigation));
        JLabel account = label((admin ? "管理员 " : "学生 ") + user.getUsername(), 15, true);
        account.setIcon(USER);
        account.setIconTextGap(8);
        account.setToolTipText(user.getUsername());
        account.setPreferredSize(new Dimension(Math.min(172, account.getPreferredSize().width), 44));
        JButton exit = link("退出登录", () -> {
            dispose();
            new CampusLogin().setVisible(true);
        });
        exit.setIcon(EXIT);
        exit.setForeground(INK);
        bar.add(panel(new GridBagLayout(), row(account, exit)), BorderLayout.EAST);
        return bar;
    }

    private void tab(String text, String title, JPanel body, Runnable refresh) {
        JButton button = new JButton(text);
        button.setBackground(WHITE);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(event -> {
            if (active != null) mark(active, false);
            active = button;
            mark(active, true);
            heading.setText(title);
            content.removeAll();
            content.add(body);
            content.revalidate();
            content.repaint();
            refresh.run();
        });
        mark(button, false);
        navigation.add(button);
    }

    static void mark(JButton button, boolean selected) {
        button.setFont(font(17, true));
        button.setForeground(selected ? TEAL : INK);
        button.setBorder(createCompoundBorder(createMatteBorder(0, 0, 3, 0, selected ? TEAL : WHITE),
                createEmptyBorder(16, 12, 13, 12)));
    }

    static JPanel split(JPanel left, JPanel right) {
        JPanel p = panel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.weightx = 0.61;
        c.insets.right = 16;
        left.setPreferredSize(new Dimension());
        right.setPreferredSize(new Dimension());
        p.add(left, c);
        c.weightx = 0.39;
        c.insets.right = 0;
        p.add(right, c);
        return p;
    }

    void message(String text, boolean error) {
        status.setText(text);
        status.setToolTipText(text);
        status.setForeground(error ? RED : TEAL);
    }

    void clearErrorOnEdit(JTextComponent field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { clear(); }
            public void removeUpdate(DocumentEvent e) { clear(); }
            public void changedUpdate(DocumentEvent e) { clear(); }
            private void clear() {
                if (RED.equals(status.getForeground())) message(" ", false);
            }
        });
    }

    void run(Callable<Result<?>> request, Consumer<Object> success) {
        status.setForeground(MUTED);
        setSelectionEnabled(content, false);
        SwingTasks.run((JComponent) getContentPane(), status, request, result -> {
            setSelectionEnabled(content, true);
            message(result.getMsg(), !result.isSuccess());
            if (result.isSuccess()) success.accept(result.getData());
        });
    }

    private void setSelectionEnabled(Container root, boolean enabled) {
        for (Component c : root.getComponents()) {
            if (c instanceof JList || c instanceof JTable) c.setEnabled(enabled);
            else if (c instanceof Container) setSelectionEnabled((Container) c, enabled);
        }
    }
}
