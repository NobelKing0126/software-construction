package view.swing;

import common.Result;
import controller.UserController;
import entity.User;

import javax.swing.*;
import java.awt.*;

import static view.swing.CampusStyle.*;

final class CampusLogin extends JFrame {
    private final JPanel form = stack();
    private final JTextField account = field("请输入账号");
    private final JPasswordField password = input(new JPasswordField() {
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!hasFocus() && getDocument().getLength() == 0) {
                g.setColor(MUTED);
                g.drawString("请输入密码", getInsets().left, (getHeight() + g.getFontMetrics().getAscent()) / 2 - 2);
            }
        }
    }, "请输入密码");
    private final JLabel message = label(" ", 14, false);
    private final JLabel title = label("欢迎回来", 38, true);
    private final JButton submit = primary("登录", this::submit);
    private final JButton toggle = link("注册学生账号", () -> switchMode(!this.registering));
    private final JLabel prompt = label("还没有账号？", 16, false);
    private boolean registering;

    CampusLogin() {
        super("校园资源预约系统");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setContentPane(surface(WHITE));
        if (LOGO != null) setIconImage(LOGO.getImage());
        add(illustration(), BorderLayout.WEST);
        form.setPreferredSize(new Dimension(486, 666));
        form.setBorder(BorderFactory.createEmptyBorder(0, 54, 0, 56));
        JLabel brand = label("校园资源预约系统", 35, true);
        brand.setIcon(LOGIN_LOGO);
        brand.setIconTextGap(14);
        line(form, brand, 62, 78);
        line(form, title, 62, 40);
        line(form, label("账号", 17, true), 26, 20);
        decorate(account, ACCOUNT);
        line(form, account, 48, 8);
        line(form, label("密码", 17, true), 26, 18);
        decorate(password, LOCK);
        line(form, password, 48, 8);
        line(form, message, 30, 3);
        line(form, submit, 54, 5);
        prompt.setForeground(MUTED);
        line(form, panel(new FlowLayout(FlowLayout.CENTER, 0, 0), prompt, toggle), 42, 20);
        add(form);
        getRootPane().setDefaultButton(submit);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void decorate(JTextField field, Icon icon) {
        field.setFont(font(17, false));
        field.setBorder(BorderFactory.createCompoundBorder(field.getBorder(),
                BorderFactory.createEmptyBorder(0, 38, 0, 0)));
        JLabel symbol = new JLabel(icon);
        symbol.setBounds(13, 10, 26, 28);
        field.add(symbol);
    }

    private void switchMode(boolean register) {
        registering = register;
        password.setText("");
        title.setText(register ? "注册学生账号" : "欢迎回来");
        prompt.setText(register ? "已有账号？" : "还没有账号？");
        toggle.setText(register ? "返回登录" : "注册学生账号");
        submit.setText(register ? "提交注册" : "登录");
        message.setForeground(MUTED);
        message.setText(register ? "密码至少 6 位" : " ");
    }

    private void submit() {
        String name = account.getText();
        String secret = PanelSupport.consumePassword(password);
        message.setForeground(MUTED);
        SwingTasks.run(form, message, () -> {
            UserController users = PanelSupport.userController();
            if (registering) return users.register(name, secret);
            Result<User> login = users.login(name, secret);
            if (!login.isSuccess()) return login;
            Result<Void> access = users.requireResourceAccess(login.getData());
            return access.isSuccess() ? login : access;
        }, result -> {
            message.setToolTipText(result.getMsg());
            if (!result.isSuccess()) {
                message.setForeground(RED);
            } else if (registering) {
                switchMode(false);
                message.setText(result.getMsg());
                message.setForeground(TEAL);
                password.requestFocusInWindow();
            } else {
                new CampusWindow((User) result.getData()).setVisible(true);
                dispose();
            }
        });
    }
}
