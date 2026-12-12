package view.swing;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;

import entity.User;
import enums.UserRole;

final class DashboardFrame extends JFrame {
    DashboardFrame(User user) {
        super("校园资源预约系统 - " + user.getUsername());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout());
        content.add(user.getRole() == UserRole.ADMIN
                ? new AdminPanel(user) : new StudentPanel(user), BorderLayout.CENTER);
        JButton logout = new JButton("退出登录");
        logout.addActionListener(event -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
        content.add(logout, BorderLayout.SOUTH);
        add(content);
        setSize(1030, 720);
        setLocationRelativeTo(null);
    }
}
