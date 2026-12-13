package view.swing;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import controller.UserController;
final class RegisterDialog extends JDialog {
    private static final int WINDOW_WIDTH = 440;
    private static final int WINDOW_HEIGHT = 220;
    private final JPanel content = new JPanel(new BorderLayout());
    private final JTextField username = new JTextField(PanelSupport.MEDIUM_FIELD_COLUMNS);
    private final JPasswordField password = new JPasswordField(PanelSupport.MEDIUM_FIELD_COLUMNS);
    private final JLabel status = new JLabel("注册后可使用学生功能。");
    RegisterDialog(JFrame owner) {
        super(owner, "注册学生账号", false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel form = PanelSupport.form();
        form.add(PanelSupport.formRow("账号", username));
        form.add(PanelSupport.formRow("密码（至少 6 位）", password));
        JButton register = PanelSupport.button("提交注册", this::register);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(register);
        content.add(form, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(register);
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setLocationRelativeTo(owner);
    }
    private void register() {
        String name = username.getText();
        String candidate = PanelSupport.consumePassword(password);
        SwingTasks.run(content, status,
                () -> PanelSupport.userController().register(name, candidate),
                result -> {
                    if (result.isSuccess()) {
                        dispose();
                    }
                });
    }
}
