package view.swing;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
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
    private static final int WINDOW_WIDTH = 430;
    private static final int WINDOW_HEIGHT = 220;
    private final JPanel content = new JPanel(new BorderLayout(PanelSupport.LAYOUT_GAP,
            PanelSupport.LAYOUT_GAP));
    private final JTextField username = new JTextField(PanelSupport.MEDIUM_FIELD_COLUMNS);
    private final JPasswordField password = new JPasswordField(PanelSupport.MEDIUM_FIELD_COLUMNS);
    private final JLabel status = new JLabel("请输入账号和密码。");
    LoginFrame() {
        super("校园资源预约系统 - 登录");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel form = PanelSupport.form();
        form.add(PanelSupport.formRow("账号", username));
        form.add(PanelSupport.formRow("密码", password));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton register = PanelSupport.button("注册",
                () -> new RegisterDialog(this).setVisible(true));
        JButton login = PanelSupport.button("登录", this::login);
        actions.add(register);
        actions.add(login);
        content.add(form, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(login);
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setLocationRelativeTo(null);
    }
    private void login() {
        String name = username.getText();
        String candidate = PanelSupport.consumePassword(password);
        SwingTasks.run(content, status, () -> {
            UserController users = PanelSupport.userController();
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
