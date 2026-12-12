package view.swing;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import common.Result;
import controller.UserController;
import entity.User;

final class LoginFrame extends JFrame {
    private final JPanel content = new JPanel(new BorderLayout(8, 8));
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);
    private final JLabel status = new JLabel("请输入账号和密码。");

    LoginFrame() {
        super("校园资源预约系统 - 登录");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel form = new JPanel();
        form.setLayout(new javax.swing.BoxLayout(form, javax.swing.BoxLayout.Y_AXIS));
        JPanel userRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        userRow.add(new JLabel("账号"));
        userRow.add(username);
        form.add(userRow);
        JPanel passwordRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        passwordRow.add(new JLabel("密码"));
        passwordRow.add(password);
        form.add(passwordRow);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton register = new JButton("注册");
        register.addActionListener(event -> new RegisterDialog(this).setVisible(true));
        JButton login = new JButton("登录");
        login.addActionListener(event -> login());
        actions.add(register);
        actions.add(login);
        content.add(form, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(login);
        setSize(430, 220);
        setLocationRelativeTo(null);
    }

    private void login() {
        String name = username.getText();
        char[] secret = password.getPassword();
        String candidate = new String(secret);
        Arrays.fill(secret, '\0');
        password.setText("");
        SwingTasks.run(content, status, () -> {
            UserController users = new UserController();
            Result<User> result = users.login(name, candidate);
            if (!result.isSuccess()) {
                return result;
            }
            Result<Void> access = users.requireResourceAccess(result.getData());
            return access.isSuccess() ? result : access;
        }, result -> {
            if (result.isSuccess()) {
                User user = (User) result.getData();
                new DashboardFrame(user).setVisible(true);
                dispose();
            }
        });
    }
}
