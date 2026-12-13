package view.swing;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import controller.ReserveController;
import controller.ResourceController;
import entity.User;
import utils.TextUtil;
final class StudentPanel extends PanelSupport {
    private final ResourceController resources = new ResourceController();
    private final ReserveController reserves = new ReserveController();
    StudentPanel(User user) {
        super("学生：" + user.getUsername());
        resources(user);
        reservations(user);
    }
    private void resources(User user) {
        JPanel fields = fields();
        JTextField keyword = field(fields, "资源名称关键词", KEYWORD_FIELD_COLUMNS);
        JTextField id = field(fields, "资源 ID", ID_FIELD_COLUMNS);
        JPanel actions = actions();
        JButton available = button("可预约资源",
                () -> run(() -> resources.queryAvailableResources(user)));
        JButton byName = button("按名称查询", () -> {
            String value = keyword.getText();
            run(() -> resources.queryResourcesByName(user, value));
        });
        JButton byId = button("按 ID 查询", () -> {
            String value = id.getText();
            run(() -> resources.queryResourceById(user, value));
        });
        actions.add(available);
        actions.add(byName);
        actions.add(byId);
        tabs.addTab("资源查看", tab(fields, actions));
    }
    private void reservations(User user) {
        JPanel fields = fields();
        JTextField resourceId = field(fields, "资源 ID", ID_FIELD_COLUMNS);
        JTextField start = field(fields, "开始时间 yyyy-MM-dd HH:mm", MEDIUM_FIELD_COLUMNS);
        JTextField end = field(fields, "结束时间 yyyy-MM-dd HH:mm", MEDIUM_FIELD_COLUMNS);
        JTextField remark = field(fields, "备注", REMARK_FIELD_COLUMNS);
        JTextField recordId = field(fields, "取消预约记录 ID", ID_FIELD_COLUMNS);
        JPanel actions = actions();
        JButton submit = button("提交预约", () -> {
            LocalDateTime from, to;
            try {
                from = TextUtil.parseDateTime(start.getText());
                to = TextUtil.parseDateTime(end.getText());
            } catch (DateTimeParseException error) {
                inputError("时间格式应为 yyyy-MM-dd HH:mm。");
                return;
            }
            String key = resourceId.getText(), note = remark.getText();
            run(() -> reserves.submitReserve(user, key, from, to, note));
        });
        JButton mine = button("我的预约", () -> run(() -> reserves.queryMyReserves(user)));
        JButton cancel = button("取消预约", () -> {
            String key = recordId.getText();
            run(() -> reserves.cancelReserve(user, key));
        });
        actions.add(submit);
        actions.add(mine);
        actions.add(cancel);
        tabs.addTab("我的预约", tab(fields, actions));
    }
}
