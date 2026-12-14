package view.swing;

import controller.ResourceController;
import dao.DaoFactory;
import entity.User;
import enums.UserRole;
import utils.ThreadPoolUtil;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;

// Run only inside a fresh, isolated file-storage fixture with Temurin 8u504.
public final class CampusSwingCheck {
    public static void main(String[] args) throws Exception {
        if (new File("user.txt").exists() || !new File("ui-test-fixture").isFile())
            throw new IllegalStateException("Use a new UI test fixture");
        try {
            User admin = new User("陈老师", "testadmin", UserRole.ADMIN, LocalDateTime.now());
            DaoFactory.getUserDao().add(admin);
            DaoFactory.getUserDao().save();
            ResourceController resources = new ResourceController();
            String[][] rooms = {{"研讨室 A203", "研讨室", "图书馆 · 二楼"}, {"实验室 B101", "实验室", "实验楼 · 一楼"},
                    {"阶梯教室 C301", "教室", "教学楼 · 三楼"}, {"羽毛球场 02", "球场", "体育馆 · 一楼"},
                    {"会议室 405", "会议室", "综合楼 · 四楼"}};
            for (String[] room : rooms)
                resources.addResource(admin, room[0], room[1], room[2], "测试资源");
            SwingMain.main(new String[0]);
            ready();
            shot("login");
            click("注册学生账号");
            text("请输入账号", "林晓");
            text("请输入密码", "short");
            click("提交注册");
            expect("不能少于");
            text("请输入密码", "teststudent");
            click("提交注册");
            text("请输入密码", "wrong");
            click("登录");
            expect("密码错误");
            login("林晓", "teststudent");
            text("输入资源关键词", "研讨");
            click("查询");
            check(edt(() -> one(JList.class).getModel().getSize()) == 1, "search");
            click("资源查看");
            check(edt(() -> one(JList.class).getModel().getSize()) == 5, "available");
            edt(() -> {
                JList<?> list = one(JList.class);
                for (int i = 0; i < list.getModel().getSize(); i++) {
                    entity.CampusResource resource = (entity.CampusResource) list.getModel().getElementAt(i);
                    if (resource.getName().equals("研讨室 A203")) list.setSelectedIndex(i);
                }
                return null;
            });
            times("invalid", "2030-12-18 16:00");
            click("提交预约");
            expect("时间格式");
            times("2030-12-18 14:00", "2030-12-18 16:00");
            text("备注", "课程小组讨论");
            shot("student");
            for (int i = 0; i < 5; i++) {
                final int index = i;
                edt(() -> { one(JList.class).setSelectedIndex(index); return null; });
                text("备注", "课程小组讨论");
                click("提交预约");
                expect("预约申请提交成功");
            }
            click("我的预约");
            rows(5);
            click("取消预约");
            expect("预约取消成功");
            shot("mine");
            click("退出登录");
            login("陈老师", "testadmin");
            shot("resources");
            click("＋ 新增资源");
            text("名称", "新增教室");
            text("类型", "教室");
            text("位置", "教学楼");
            click("新增资源");
            expect("资源新增成功");
            text("名称", "修改教室");
            click("修改资源");
            expect("资源修改成功");
            click("预约审核");
            rows(4);
            edt(() -> { one(JRadioButton.class, "驳回").doClick(); return null; });
            click("提交审核");
            expect("驳回原因不能为空");
            text("驳回原因", "该时段用于馆内培训");
            shot("admin");
            click("提交审核");
            expect("审核驳回");
            rows(3);
            click("提交审核");
            expect("审核通过");
            rows(2);
            click("全部预约");
            rows(5);
            text("输入用户名", "林晓");
            click("查询");
            rows(5);
            edt(() -> { one(JComboBox.class).setSelectedIndex(2); return null; });
            click("查询");
            rows(2);
            click("预约统计");
            shot("stats");
            click("资源统计");
            rows(5);
            click("用户统计");
            rows(1);
            text("TopN", "abc");
            click("热门资源");
            expect("TopN 请输入整数");
            text("TopN", "2");
            click("热门资源");
            rows(2);
            click("操作日志");
            text("查询用户名", "林晓");
            click("按用户查询");
            check(edt(() -> one(JTable.class).getRowCount()) > 0, "logs");
            shot("logs");
            System.out.println("PASS campus Swing workflow");
        } finally {
            edt(() -> { for (Window w : Window.getWindows()) w.dispose(); return null; });
            ThreadPoolUtil.shutdown();
        }
    }

    private static void login(String user, String password) throws Exception {
        text("请输入账号", user);
        text("请输入密码", password);
        click("登录");
        expect("退出登录");
    }

    private static void times(String from, String to) throws Exception {
        edt(() -> {
            List<JTextField> fields = find(JTextField.class, "yyyy-MM-dd HH:mm");
            fields.get(0).setText(from);
            fields.get(1).setText(to);
            return null;
        });
    }

    private static void rows(int count) throws Exception {
        check(edt(() -> one(JTable.class).getRowCount()) == count, "rows " + count);
    }

    private static void shot(String name) throws Exception {
        BufferedImage image = edt(() -> {
            Container c = frame().getContentPane();
            c.validate();
            BufferedImage result = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = result.createGraphics();
            c.paint(g);
            g.dispose();
            return result;
        });
        ImageIO.write(image, "png", new File(name + ".png"));
    }

    private static JFrame frame() {
        for (Window w : Window.getWindows()) if (w instanceof JFrame && w.isShowing()) return (JFrame) w;
        return null;
    }

    private static void ready() throws Exception {
        for (int i = 0; i < 250; i++) {
            Thread.sleep(40);
            if (edt(() -> frame() != null && !find(JButton.class, null).isEmpty()
                    && find(JButton.class, null).get(0).isEnabled())) return;
        }
        throw new AssertionError("window not ready");
    }

    private static void click(String name) throws Exception {
        System.out.println(name);
        edt(() -> { one(JButton.class, name).doClick(0); return null; });
        ready();
    }

    private static void text(String hint, String value) throws Exception {
        edt(() -> { one(JTextComponent.class, hint).setText(value); return null; });
    }

    private static void expect(String... choices) throws Exception {
        String labels = edt(() -> {
            StringBuilder text = new StringBuilder();
            for (JLabel l : find(JLabel.class, null)) text.append(l.getText()).append(' ');
            for (JButton b : find(JButton.class, null)) text.append(b.getText()).append(' ');
            return text.toString();
        });
        for (String choice : choices) if (labels.contains(choice)) return;
        throw new AssertionError(labels);
    }

    private static <T> T one(Class<T> type, String... key) {
        String name = key.length == 0 ? null : key[0];
        List<T> items = find(type, name);
        check(!items.isEmpty(), "missing " + type + " " + name);
        return items.get(0);
    }

    private static <T> List<T> find(Class<T> type, String key) {
        List<T> items = new ArrayList<>();
        collect(frame(), type, key, items);
        return items;
    }

    private static <T> void collect(Container root, Class<T> type, String key, List<T> list) {
        for (Component c : root.getComponents()) {
            if (!c.isShowing()) continue;
            if (type.isInstance(c) && (key == null || key.equals(c instanceof AbstractButton
                    ? ((AbstractButton) c).getText() : c.getAccessibleContext().getAccessibleName())))
                list.add(type.cast(c));
            if (c instanceof Container) collect((Container) c, type, key, list);
        }
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
