package view.swing;
import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.text.JTextComponent;
import common.Result;
import common.exception.BusinessException;
import common.exception.DataAccessException;
// Controller calls may load files or use JDBC, so every call runs off the event thread.
final class SwingTasks {
    private SwingTasks() {
    }
    static void run(JComponent root, JLabel status, Callable<Result<?>> action,
                    Consumer<Result<?>> finished) {
        setEnabled(root, false);
        status.setText("正在处理，请稍候…");
        new SwingWorker<Result<?>, Void>() {
            @Override
            protected Result<?> doInBackground() {
                try {
                    return action.call();
                } catch (Exception | LinkageError error) {
                    return Result.fail(safeMessage(error));
                }
            }
            @Override
            protected void done() {
                Result<?> result;
                try {
                    result = get();
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    result = Result.fail("操作被中断，请重试。");
                } catch (ExecutionException error) {
                    result = Result.fail(safeMessage(error.getCause()));
                }
                setEnabled(root, true);
                status.setText(result.getMsg());
                finished.accept(result);
            }
        }.execute();
    }
    private static String safeMessage(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof BusinessException || cause instanceof DataAccessException) {
                return cause.getMessage();
            }
        }
        return "系统暂不可用，请稍后重试或联系管理员。";
    }
    private static void setEnabled(Component component, boolean enabled) {
        boolean readOnlyOutput = component instanceof JTextArea
                && !((JTextArea) component).isEditable();
        if (component instanceof AbstractButton || component instanceof JTextComponent && !readOnlyOutput
                || component instanceof JComboBox || component instanceof JTabbedPane) {
            component.setEnabled(enabled);
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                setEnabled(child, enabled);
            }
        }
    }
}
