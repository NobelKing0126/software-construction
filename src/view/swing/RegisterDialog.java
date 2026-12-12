package view.swing;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import controller.UserController;

final class RegisterDialog extends JDialog {
    private final JPanel content = new JPanel(new BorderLayout());
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);
    private final JLabel status = new JLabel("注册后可使用学生功能。");

    RegisterDialog(JFrame owner) {
        super(owner, "注册学生账号", false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel form = new JPanel();
        form.setLayout(new javax.swing.BoxLayout(form, javax.swing.BoxLayout.Y_AXIS));
        JPanel userRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        userRow.add(new JLabel("账号"));
        userRow.add(username);
        form.add(userRow);
        JPanel passwordRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        passwordRow.add(new JLabel("密码（至少 6 位）"));
        passwordRow.add(password);
        form.add(passwordRow);
        JButton register = new JButton("提交注册");
        register.addActionListener(event -> register());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(register);
        content.add(form, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(register);
        setSize(440, 220);
        setLocationRelativeTo(owner);
    }

    private void register() {
        String name = username.getText();
        char[] secret = password.getPassword();
        String candidate = new String(secret);
        Arrays.fill(secret, '\0');
        password.setText("");
        SwingTasks.run(content, status, () -> new UserController().register(name, candidate),
                result -> {
                    if (result.isSuccess()) {
                        dispose();
                    }
                });
    }
}
