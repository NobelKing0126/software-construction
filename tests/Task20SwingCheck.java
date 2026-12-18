package view.swing;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import common.Result;
import utils.ThreadPoolUtil;
import controller.OperationLogController;
import controller.ReserveController;
import controller.ResourceController;
import dao.DaoFactory;
import entity.CampusResource;
import entity.ResourceStatDTO;
import entity.ReserveRecord;
import entity.User;
import enums.ReserveStatus;
import enums.ResourceStatus;
import enums.UserRole;

/** GUI integration checks using actual Swing windows and Controller/DAO state. */
public final class Task20SwingCheck {
    private static final Path IDS = Paths.get("gui-ids.txt");

    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            throw new AssertionError("Desktop session required for Swing workflow.");
        }
        try {
            switch (args[0]) {
                case "workflow":
                    workflow(Paths.get(args[1]));
                    break;
                case "restart":
                    restart();
                    break;
                case "failure":
                    failure();
                    break;
                default:
                    throw new IllegalArgumentException("Unknown test mode");
            }
            System.out.println("PASS swing-" + args[0]);
        } finally {
            onEdt(() -> {
                for (Window window : Window.getWindows()) {
                    window.dispose();
                }
            });
            ThreadPoolUtil.shutdown();
        }
    }

    private static void workflow(Path screenshotDir) throws Exception {
        User admin = new User("admin-v60", "adminpass", UserRole.ADMIN, LocalDateTime.now());
        DaoFactory.getUserDao().add(admin);
        DaoFactory.getUserDao().save();
        testWorkerThreads();

        LoginFrame login = onEdt(() -> {
            LoginFrame frame = new LoginFrame();
            frame.setVisible(true);
            return frame;
        });
        screenshot(login, screenshotDir.resolve("V6.0-login.png"));
        click(login, "注册");
        JDialog register = awaitWindow(JDialog.class);
        set(register, "账号", "student-v60");
        set(register, "密码（至少 6 位）", "short");
        click(register, "提交注册");
        awaitLabel(register, "密码不能为空且长度不能少于");
        set(register, "密码（至少 6 位）", "studentpass");
        click(register, "提交注册");
        awaitClosed(register);

        set(login, "账号", "student-v60");
        set(login, "密码", "wrong");
        click(login, "登录");
        awaitLabel(login, "密码错误");
        set(login, "密码", "studentpass");
        click(login, "登录");
        DashboardFrame student = awaitWindow(DashboardFrame.class);
        click(student, "可预约资源");
        awaitOutput(student, "当前没有可预约资源");
        click(student, "退出登录");

        login = awaitWindow(LoginFrame.class);
        set(login, "账号", "admin-v60");
        set(login, "密码", "adminpass");
        click(login, "登录");
        DashboardFrame adminFrame = awaitWindow(DashboardFrame.class);
        tab(adminFrame, "资源管理");
        set(adminFrame, "名称 / 查询关键词", "实验室 A101");
        set(adminFrame, "类型", "实验室");
        set(adminFrame, "位置", "教学楼 A");
        set(adminFrame, "描述", "投影设备");
        click(adminFrame, "新增资源");
        String resource1 = captureId(awaitOutput(adminFrame, "资源新增成功"), "id");
        set(adminFrame, "资源 ID", resource1);
        set(adminFrame, "名称 / 查询关键词", "实验室 A102");
        click(adminFrame, "修改资源");
        awaitOutput(adminFrame, "资源修改成功");
        click(adminFrame, "全部资源");
        awaitOutput(adminFrame, "实验室 A102");
        click(adminFrame, "按 ID 查询");
        awaitOutput(adminFrame, resource1);
        click(adminFrame, "按名称查询");
        awaitOutput(adminFrame, "实验室 A102");
        set(adminFrame, "名称 / 查询关键词", "实验室 B101");
        click(adminFrame, "新增资源");
        String resource2 = captureId(awaitOutput(adminFrame, "资源新增成功"), "id");
        screenshot(adminFrame, screenshotDir.resolve("V6.0-admin.png"));
        click(adminFrame, "退出登录");

        login = awaitWindow(LoginFrame.class);
        set(login, "账号", "student-v60");
        set(login, "密码", "studentpass");
        click(login, "登录");
        student = awaitWindow(DashboardFrame.class);
        click(student, "可预约资源");
        awaitOutput(student, "实验室 A102");
        tab(student, "我的预约");
        set(student, "资源 ID", resource1);
        set(student, "开始时间 yyyy-MM-dd HH:mm", "not-a-date");
        set(student, "结束时间 yyyy-MM-dd HH:mm", "2030-01-01 11:00");
        click(student, "提交预约");
        awaitOutput(student, "时间格式应为");
        set(student, "开始时间 yyyy-MM-dd HH:mm", "2030-01-01 10:00");
        click(student, "提交预约");
        String cancelled = captureId(awaitOutput(student, "预约申请提交成功"), "recordId");
        set(student, "取消预约记录 ID", cancelled);
        click(student, "取消预约");
        awaitOutput(student, "预约取消成功");
        click(student, "提交预约");
        String approved = captureId(awaitOutput(student, "预约申请提交成功"), "recordId");
        set(student, "资源 ID", resource2);
        click(student, "提交预约");
        String rejected = captureId(awaitOutput(student, "预约申请提交成功"), "recordId");
        click(student, "我的预约");
        awaitOutput(student, rejected);
        screenshot(student, screenshotDir.resolve("V6.0-student.png"));
        click(student, "退出登录");

        login = awaitWindow(LoginFrame.class);
        set(login, "账号", "admin-v60");
        set(login, "密码", "adminpass");
        click(login, "登录");
        adminFrame = awaitWindow(DashboardFrame.class);
        tab(adminFrame, "预约审核");
        click(adminFrame, "待审核");
        awaitOutput(adminFrame, approved);
        set(adminFrame, "预约记录 ID", approved);
        click(adminFrame, "提交审核");
        awaitOutput(adminFrame, "预约审核通过");
        set(adminFrame, "预约记录 ID", rejected);
        selectCombo(adminFrame, "REJECT");
        click(adminFrame, "提交审核");
        awaitOutput(adminFrame, "驳回原因不能为空");
        set(adminFrame, "驳回原因", "课程冲突");
        click(adminFrame, "提交审核");
        awaitOutput(adminFrame, "课程冲突");
        tab(adminFrame, "预约统计");
        click(adminFrame, "状态汇总");
        awaitOutput(adminFrame, "PASS=1");
        click(adminFrame, "资源统计");
        awaitOutput(adminFrame, resource1);
        click(adminFrame, "用户统计");
        awaitOutput(adminFrame, "student-v60");
        set(adminFrame, "热门资源 TopN", "abc");
        click(adminFrame, "热门资源");
        awaitOutput(adminFrame, "TopN 请输入整数");
        set(adminFrame, "热门资源 TopN", "5");
        click(adminFrame, "热门资源");
        awaitOutput(adminFrame, resource1);
        tab(adminFrame, "操作日志");
        click(adminFrame, "全部日志");
        awaitOutput(adminFrame, "用户登录");
        set(adminFrame, "查询用户名", "student-v60");
        click(adminFrame, "按用户查询");
        awaitOutput(adminFrame, "student-v60");
        tab(adminFrame, "资源管理");
        set(adminFrame, "资源 ID", resource1);
        click(adminFrame, "按 ID 查询");
        awaitOutput(adminFrame, "OCCUPIED");
        click(adminFrame, "删除资源");
        awaitOutput(adminFrame, "不能删除资源");
        set(adminFrame, "资源 ID", resource2);
        click(adminFrame, "删除资源");
        awaitOutput(adminFrame, "资源删除成功");

        User studentUser = DaoFactory.getUserDao().findByUsername("student-v60");
        check(!new ResourceController().addResource(studentUser, "非法", "", "", "").isSuccess(),
                "student admin boundary");
        check(!new ReserveController().queryAllReserves(studentUser).isSuccess(),
                "student reserve boundary");
        check(!new OperationLogController().queryAllLogs(studentUser).isSuccess(),
                "student log boundary");
        check(ThreadPoolUtil.awaitIdle(), "async logs idle");
        Files.write(IDS, (resource1 + "\n" + resource2 + "\n" + cancelled + "\n"
                + approved + "\n" + rejected + "\n").getBytes("UTF-8"));
    }

    private static void restart() throws Exception {
        List<String> ids = Files.readAllLines(IDS);
        User admin = DaoFactory.getUserDao().findByUsername("admin-v60");
        User student = DaoFactory.getUserDao().findByUsername("student-v60");
        check(admin != null && student != null, "users persisted");
        CampusResource resource = new ResourceController().queryResourceById(admin, ids.get(0)).getData();
        check(resource != null && resource.getStatus() == ResourceStatus.OCCUPIED,
                "resource status persisted");
        check(!new ResourceController().queryResourceById(admin, ids.get(1)).isSuccess(),
                "resource delete persisted");
        List<ReserveRecord> records = new ReserveController().queryMyReserves(student).getData();
        check(records != null && records.size() == 3, "reservations persisted");
        check(records.stream().anyMatch(item -> ids.get(2).equals(item.getRecordId())
                && item.getStatus() == ReserveStatus.CANCEL), "cancel persisted");
        check(records.stream().anyMatch(item -> ids.get(3).equals(item.getRecordId())
                && item.getStatus() == ReserveStatus.PASS), "approval persisted");
        check(records.stream().anyMatch(item -> ids.get(4).equals(item.getRecordId())
                && item.getStatus() == ReserveStatus.REJECT
                && "课程冲突".equals(item.getRejectReason())), "reason persisted");
        Map<ReserveStatus, Long> summary = new ReserveController().queryStatusSummary(admin).getData();
        check(summary != null && summary.get(ReserveStatus.PENDING) == 0L
                && summary.get(ReserveStatus.CANCEL) == 1L
                && summary.get(ReserveStatus.PASS) == 1L
                && summary.get(ReserveStatus.REJECT) == 1L, "status totals persisted");
        List<ResourceStatDTO> stats = new ReserveController().queryResourceStats(admin).getData();
        check(stats != null && stats.stream().anyMatch(item -> ids.get(0).equals(item.getResourceId())
                && item.getTotalApplyCount() == 2 && item.getPassCount() == 1
                && item.getCancelCount() == 1 && item.getPassRate() == 0.5),
                "resource statistics persisted");
        check(!new OperationLogController().queryAllLogs(admin).getData().isEmpty(), "logs persisted");
        LoginFrame login = onEdt(() -> {
            LoginFrame frame = new LoginFrame();
            frame.setVisible(true);
            return frame;
        });
        set(login, "账号", "student-v60");
        set(login, "密码", "studentpass");
        click(login, "登录");
        DashboardFrame studentFrame = awaitWindow(DashboardFrame.class);
        tab(studentFrame, "我的预约");
        click(studentFrame, "我的预约");
        awaitOutput(studentFrame, ids.get(4));
    }

    private static void failure() throws Exception {
        LoginFrame login = onEdt(() -> {
            LoginFrame frame = new LoginFrame();
            frame.setVisible(true);
            return frame;
        });
        set(login, "账号", "student-v60");
        set(login, "密码", "studentpass");
        click(login, "登录");
        awaitLabel(login, "失败");
        check(onEdt((Callable<Boolean>) login::isVisible), "failure keeps window responsive");
    }

    private static void testWorkerThreads() throws Exception {
        JPanel root = new JPanel();
        JLabel status = new JLabel();
        root.add(status);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean background = new AtomicBoolean();
        AtomicBoolean callback = new AtomicBoolean();
        onEdt(() -> SwingTasks.run(root, status, () -> {
            background.set(!SwingUtilities.isEventDispatchThread());
            return Result.success("ok");
        }, result -> {
            callback.set(SwingUtilities.isEventDispatchThread() && result.isSuccess());
            latch.countDown();
        }));
        check(latch.await(10, TimeUnit.SECONDS) && background.get() && callback.get(),
                "SwingWorker thread split");
    }

    private static void screenshot(JFrame frame, Path path) throws Exception {
        Dimension size = onEdt((Callable<Dimension>) frame::getSize);
        BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB);
        onEdt(() -> {
            java.awt.Graphics2D graphics = image.createGraphics();
            frame.printAll(graphics);
            graphics.dispose();
        });
        Files.createDirectories(path.getParent());
        ImageIO.write(image, "png", path.toFile());
        System.out.println("SCREENSHOT " + path.toAbsolutePath());
    }

    private static String captureId(String output, String property) {
        Matcher matcher = Pattern.compile(property + "=(?:'([^']+)'|([^,}\\s]+))").matcher(output);
        check(matcher.find(), "missing " + property + " in GUI result");
        return matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
    }

    private static void click(Window window, String text) throws Exception {
        onEdt(() -> {
            JButton button = find(window, component -> component instanceof JButton
                    && text.equals(((JButton) component).getText()), JButton.class);
            check(button != null && button.isEnabled(), "button " + text);
            button.doClick();
        });
    }

    private static void set(Window window, String label, String value) throws Exception {
        onEdt(() -> {
            Container scope = window;
            if (window instanceof DashboardFrame) {
                JTabbedPane tabs = find(window, component -> component instanceof JTabbedPane,
                        JTabbedPane.class);
                scope = (Container) tabs.getSelectedComponent();
            }
            JLabel fieldLabel = find(scope, component -> component instanceof JLabel
                    && label.equals(((JLabel) component).getText()), JLabel.class);
            check(fieldLabel != null, "field " + label);
            JTextField field = find(fieldLabel.getParent(),
                    component -> component instanceof JTextField, JTextField.class);
            check(field != null && field.isEnabled(), "input " + label);
            field.setText(value);
        });
    }

    private static void tab(Window window, String title) throws Exception {
        onEdt(() -> {
            JTabbedPane tabs = find(window, component -> component instanceof JTabbedPane,
                    JTabbedPane.class);
            check(tabs != null, "tabs");
            for (int i = 0; i < tabs.getTabCount(); i++) {
                if (title.equals(tabs.getTitleAt(i))) {
                    tabs.setSelectedIndex(i);
                    return;
                }
            }
            throw new AssertionError("missing tab " + title);
        });
    }

    private static void selectCombo(Window window, String item) throws Exception {
        onEdt(() -> {
            javax.swing.JComboBox<?> box = find(window,
                    component -> component instanceof javax.swing.JComboBox
                            && containsItem((javax.swing.JComboBox<?>) component, item),
                    javax.swing.JComboBox.class);
            check(box != null, "combo item " + item);
            box.setSelectedItem(enums.AuditDecision.REJECT);
        });
    }

    private static boolean containsItem(javax.swing.JComboBox<?> box, String item) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (item.equals(String.valueOf(box.getItemAt(i)))) {
                return true;
            }
        }
        return false;
    }

    private static String awaitOutput(Window window, String text) throws Exception {
        String last = "";
        for (int i = 0; i < 150; i++) {
            String value = onEdt(() -> {
                JTextArea area = find(window, component -> component instanceof JTextArea,
                        JTextArea.class);
                return area == null ? "" : area.getText();
            });
            if (value.contains(text)) {
                return value;
            }
            last = value;
            Thread.sleep(100);
        }
        throw new AssertionError("GUI output did not contain: " + text + "; actual: " + last);
    }

    private static void awaitLabel(Window window, String text) throws Exception {
        for (int i = 0; i < 150; i++) {
            boolean matched = onEdt(() -> find(window, component -> component instanceof JLabel
                    && ((JLabel) component).getText().contains(text), JLabel.class) != null);
            if (matched) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("GUI status did not contain: " + text);
    }

    private static void awaitClosed(Window window) throws Exception {
        for (int i = 0; i < 150; i++) {
            if (!onEdt((Callable<Boolean>) window::isDisplayable)) {
                return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Window remained open");
    }

    private static <T extends Window> T awaitWindow(Class<T> type) throws Exception {
        for (int i = 0; i < 150; i++) {
            for (Window window : Window.getWindows()) {
                if (type.isInstance(window) && window.isVisible() && window.isDisplayable()) {
                    return type.cast(window);
                }
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Window did not open: " + type.getSimpleName());
    }

    private static <T extends Component> T find(Container root, Predicate<Component> test,
                                                 Class<T> type) {
        for (Component child : root.getComponents()) {
            if (test.test(child)) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                T found = find((Container) child, test, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void onEdt(Runnable action) throws Exception {
        onEdt(() -> {
            action.run();
            return null;
        });
    }

    private static <T> T onEdt(Callable<T> action) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            return action.call();
        }
        AtomicReference<T> value = new AtomicReference<T>();
        AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                value.set(action.call());
            } catch (Throwable error) {
                failure.set(error);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        return value.get();
    }
}
