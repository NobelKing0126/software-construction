package view.swing;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Function;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import common.Result;
import controller.UserController;
import entity.OperationLogRecord;
abstract class PanelSupport extends JPanel {
    static final int LAYOUT_GAP = 8;
    private static final int OUTPUT_WIDTH = 850;
    private static final int OUTPUT_HEIGHT = 260;
    static final int SHORT_FIELD_COLUMNS = 8;
    static final int MEDIUM_FIELD_COLUMNS = 18;
    static final int KEYWORD_FIELD_COLUMNS = 28;
    static final int WIDE_FIELD_COLUMNS = 30;
    static final int REMARK_FIELD_COLUMNS = 36;
    static final int ID_FIELD_COLUMNS = 38;
    private static final Map<Class<?>, Function<Object, String>> FORMATTERS =
            Collections.<Class<?>, Function<Object, String>>singletonMap(
                    OperationLogRecord.class, value -> compactLog((OperationLogRecord) value));
    private static final Object USER_CONTROLLER_LOCK = new Object();
    private static UserController sharedUserController;
    private final JLabel status = new JLabel("请选择操作。");
    private final JTextArea output = new JTextArea();
    protected final JTabbedPane tabs = new JTabbedPane();
    PanelSupport(String title) {
        super(new BorderLayout(LAYOUT_GAP, LAYOUT_GAP));
        add(new JLabel(title), BorderLayout.NORTH);
        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(output);
        scroll.setPreferredSize(new Dimension(OUTPUT_WIDTH, OUTPUT_HEIGHT));
        JPanel lower = new JPanel(new BorderLayout());
        lower.add(scroll, BorderLayout.CENTER);
        lower.add(status, BorderLayout.SOUTH);
        add(tabs, BorderLayout.CENTER);
        add(lower, BorderLayout.SOUTH);
    }
    protected JPanel fields() { return form(); }
    protected JTextField field(JPanel panel, String label, int columns) {
        JTextField input = new JTextField(columns);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row.add(new JLabel(label));
        row.add(input);
        panel.add(row);
        return input;
    }
    protected JPanel tab(JPanel fields, JPanel actions) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(fields), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }
    protected JPanel actions() { return new JPanel(new FlowLayout(FlowLayout.LEFT)); }
    static JPanel form() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }
    static JPanel formRow(String label, JTextField field) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row.add(new JLabel(label));
        row.add(field);
        return row;
    }
    static String consumePassword(JPasswordField field) {
        char[] secret = field.getPassword();
        String value = new String(secret);
        Arrays.fill(secret, '\0');
        field.setText("");
        return value;
    }
    static UserController userController() {
        synchronized (USER_CONTROLLER_LOCK) {
            if (sharedUserController == null) sharedUserController = new UserController();
            return sharedUserController;
        }
    }
    static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(event -> action.run());
        return button;
    }
    static <E extends Enum<E>> JComboBox<E> comboBox(Class<E> type) {
        return new JComboBox<E>(type.getEnumConstants());
    }
    protected void run(Callable<Result<?>> action) {
        output.setText("正在处理，请稍候…");
        JComponent controls = getRootPane() == null ? this
                : (JComponent) getRootPane().getContentPane();
        SwingTasks.run(controls, status, action, this::showResult);
    }
    protected void inputError(String message) { status.setText(message); output.setText(message); }
    private void showResult(Result<?> result) {
        Object data = result.getData();
        if (!result.isSuccess() || data == null) {
            output.setText(result.getMsg());
        } else if (data instanceof List<?>) {
            List<?> entries = (List<?>) data;
            if (entries.isEmpty()) output.setText(result.getMsg() + "\n（无记录）");
            else {
                StringBuilder lines = new StringBuilder();
                lines.append(result.getMsg()).append('\n');
                for (Object entry : entries) {
                    lines.append(format(entry)).append('\n');
                }
                output.setText(lines.toString());
            }
        } else if (data instanceof Map<?, ?>) {
            output.setText(result.getMsg() + "\n" + data);
        } else {
            output.setText(result.getMsg() + "\n" + format(data));
        }
        output.setCaretPosition(0);
    }
    private String format(Object data) {
        Function<Object, String> formatter = FORMATTERS.get(data.getClass());
        return formatter == null ? String.valueOf(data) : formatter.apply(data);
    }
    private static String compactLog(OperationLogRecord log) {
        return log.getOperateTime() + "  " + log.getUsername() + "  "
                + log.getOperationDesc() + "  " + log.getResultInfo();
    }
}
