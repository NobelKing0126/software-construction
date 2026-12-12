package view.swing;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;

import controller.ReserveController;
import controller.ResourceController;
import entity.User;

final class StudentPanel extends PanelSupport {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    StudentPanel(User user) {
        super("学生：" + user.getUsername());
        resources(user);
        reservations(user);
    }

    private void resources(User user) {
        JPanel fields = fields();
        JTextField keyword = field(fields, "资源名称关键词", 28);
        JTextField id = field(fields, "资源 ID", 38);
        JPanel actions = actions();
        JButton available = new JButton("可预约资源");
        available.addActionListener(event -> run(() -> new ResourceController().queryAvailableResources(user)));
        JButton byName = new JButton("按名称查询");
        byName.addActionListener(event -> {
            String value = keyword.getText();
            run(() -> new ResourceController().queryResourcesByName(user, value));
        });
        JButton byId = new JButton("按 ID 查询");
        byId.addActionListener(event -> {
            String value = id.getText();
            run(() -> new ResourceController().queryResourceById(user, value));
        });
        actions.add(available);
        actions.add(byName);
        actions.add(byId);
        tabs.addTab("资源查看", tab(fields, actions));
    }

    private void reservations(User user) {
        JPanel fields = fields();
        JTextField resourceId = field(fields, "资源 ID", 38);
        JTextField start = field(fields, "开始时间 yyyy-MM-dd HH:mm", 18);
        JTextField end = field(fields, "结束时间 yyyy-MM-dd HH:mm", 18);
        JTextField remark = field(fields, "备注", 36);
        JTextField recordId = field(fields, "取消预约记录 ID", 38);
        JPanel actions = actions();
        JButton submit = new JButton("提交预约");
        submit.addActionListener(event -> {
            LocalDateTime from, to;
            try {
                from = LocalDateTime.parse(start.getText(), TIME);
                to = LocalDateTime.parse(end.getText(), TIME);
            } catch (DateTimeParseException error) {
                inputError("时间格式应为 yyyy-MM-dd HH:mm。");
                return;
            }
            String key = resourceId.getText(), note = remark.getText();
            run(() -> new ReserveController().submitReserve(user, key, from, to, note));
        });
        JButton mine = new JButton("我的预约");
        mine.addActionListener(event -> run(() -> new ReserveController().queryMyReserves(user)));
        JButton cancel = new JButton("取消预约");
        cancel.addActionListener(event -> {
            String key = recordId.getText();
            run(() -> new ReserveController().cancelReserve(user, key));
        });
        actions.add(submit);
        actions.add(mine);
        actions.add(cancel);
        tabs.addTab("我的预约", tab(fields, actions));
    }
}
