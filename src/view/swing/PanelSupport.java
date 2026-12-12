package view.swing;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import common.Result;
import entity.OperationLogRecord;

abstract class PanelSupport extends JPanel {
    private final JLabel status = new JLabel("请选择操作。");
    private final JTextArea output = new JTextArea();
    protected final JTabbedPane tabs = new JTabbedPane();

    PanelSupport(String title) {
        super(new BorderLayout(8, 8));
        add(new JLabel(title), BorderLayout.NORTH);
        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(output);
        scroll.setPreferredSize(new Dimension(850, 260));
        JPanel lower = new JPanel(new BorderLayout());
        lower.add(scroll, BorderLayout.CENTER);
        lower.add(status, BorderLayout.SOUTH);
        add(tabs, BorderLayout.CENTER);
        add(lower, BorderLayout.SOUTH);
    }

    protected JPanel fields() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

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

    protected JPanel actions() {
        return new JPanel(new FlowLayout(FlowLayout.LEFT));
    }

    protected void run(Callable<Result<?>> action) {
        output.setText("正在处理，请稍候…");
        JComponent controls = getRootPane() == null ? this
                : (JComponent) getRootPane().getContentPane();
        SwingTasks.run(controls, status, action, this::showResult);
    }

    protected void inputError(String message) {
        status.setText(message);
        output.setText(message);
    }

    private void showResult(Result<?> result) {
        Object data = result.getData();
        if (!result.isSuccess() || data == null) {
            output.setText(result.getMsg());
        } else if (data instanceof List<?>) {
            List<?> entries = (List<?>) data;
            if (entries.isEmpty()) {
                output.setText(result.getMsg() + "\n（无记录）");
            } else {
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
        if (data instanceof OperationLogRecord) {
            OperationLogRecord log = (OperationLogRecord) data;
            return log.getOperateTime() + "  " + log.getUsername() + "  "
                    + log.getOperationDesc() + "  " + log.getResultInfo();
        }
        return String.valueOf(data);
    }
}
