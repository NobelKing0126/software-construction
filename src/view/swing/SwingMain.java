package view.swing;

import java.awt.GraphicsEnvironment;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import common.util.ThreadPoolUtil;

// Run with Temurin JDK 8 (1.8.0_504); storage configuration comes from the Java cwd.
public final class SwingMain {
    private SwingMain() {
    }

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("当前环境不支持图形界面，请在桌面环境运行。");
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(ThreadPoolUtil::shutdown, "log-shutdown"));
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The default look and feel is usable on every supported desktop.
            }
            new LoginFrame().setVisible(true);
        });
    }
}
