package view.swing;
import java.awt.GraphicsEnvironment;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import dao.DaoFactory;
import utils.ThreadPoolUtil;
// Run with Temurin JDK 8 (1.8.0_504); storage configuration comes from the Java cwd.
public final class SwingMain {
    private SwingMain() {
    }
    public static void main(String[] args) {
        if (!initialize()) return;
        initializeShutdownHook();
        if (args.length == 0 || !"--classic".equals(args[0])) {
            SwingUtilities.invokeLater(() -> new CampusLogin().setVisible(true));
            return;
        }
        launchWindow();
    }
    private static boolean initialize() {
        if (!checkEnvironment()) return false;
        initializeCoreData();
        return true;
    }
    private static boolean checkEnvironment() {
        if (!GraphicsEnvironment.isHeadless()) {
            return true;
        }
        System.err.println("当前环境不支持图形界面，请在桌面环境运行。");
        return false;
    }
    private static void initializeCoreData() {
        try {
            DaoFactory.getUserDao();
        } catch (RuntimeException ignored) {
            // The login action reports the same storage failure in the UI.
        }
    }
    private static void initializeShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(ThreadPoolUtil::shutdown, "log-shutdown"));
    }
    private static void launchWindow() {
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
