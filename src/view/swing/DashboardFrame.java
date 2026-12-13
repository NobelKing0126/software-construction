package view.swing;
import java.awt.BorderLayout;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import entity.User;
import enums.UserRole;
final class DashboardFrame extends JFrame {
    private static final int WINDOW_WIDTH = 1030;
    private static final int WINDOW_HEIGHT = 720;
    private static final Map<UserRole, Function<User, JPanel>> PANELS = panels();
    DashboardFrame(User user) {
        super("校园资源预约系统 - " + user.getUsername());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout());
        content.add(PANELS.get(user.getRole()).apply(user), BorderLayout.CENTER);
        JButton logout = new JButton("退出登录");
        logout.addActionListener(event -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
        content.add(logout, BorderLayout.SOUTH);
        add(content);
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setLocationRelativeTo(null);
    }
    private static Map<UserRole, Function<User, JPanel>> panels() {
        Map<UserRole, Function<User, JPanel>> panels =
                new EnumMap<UserRole, Function<User, JPanel>>(UserRole.class);
        panels.put(UserRole.ADMIN, AdminPanel::new);
        panels.put(UserRole.STUDENT, StudentPanel::new);
        return panels;
    }
}
