package view.swing;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import controller.OperationLogController;
import controller.ReserveController;
import controller.ResourceController;
import entity.User;
import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.ResourceStatus;
final class AdminPanel extends PanelSupport {
    private static final int DEFAULT_TOP_N = 5;
    private final ResourceController resources = new ResourceController();
    private final ReserveController reserves = new ReserveController();
    private final OperationLogController logs = new OperationLogController();
    AdminPanel(User user) {
        super("管理员：" + user.getUsername());
        resources(user);
        reservations(user);
        logs(user);
        statistics(user);
    }
    private void resources(User user) {
        JPanel fields = fields();
        JTextField id = field(fields, "资源 ID", ID_FIELD_COLUMNS);
        JTextField name = field(fields, "名称 / 查询关键词", WIDE_FIELD_COLUMNS);
        JTextField type = field(fields, "类型", WIDE_FIELD_COLUMNS);
        JTextField location = field(fields, "位置", WIDE_FIELD_COLUMNS);
        JTextField description = field(fields, "描述", WIDE_FIELD_COLUMNS);
        JComboBox<ResourceStatus> status = comboBox(ResourceStatus.class);
        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusRow.add(new JLabel("修改后的状态"));
        statusRow.add(status);
        fields.add(statusRow);
        JPanel actions = actions();
        JButton all = button("全部资源", () -> run(() -> resources.queryAllResources(user)));
        JButton byName = button("按名称查询", () -> {
            String value = name.getText();
            run(() -> resources.queryResourcesByName(user, value));
        });
        JButton byId = button("按 ID 查询", () -> {
            String value = id.getText();
            run(() -> resources.queryResourceById(user, value));
        });
        JButton add = button("新增资源", () -> {
            String n = name.getText(), t = type.getText(), l = location.getText(), d = description.getText();
            run(() -> resources.addResource(user, n, t, l, d));
        });
        JButton modify = button("修改资源", () -> {
            String key = id.getText(), n = name.getText(), t = type.getText(), l = location.getText();
            ResourceStatus selected = (ResourceStatus) status.getSelectedItem();
            run(() -> resources.modifyResource(user, key, n, t, l, selected));
        });
        JButton delete = button("删除资源", () -> {
            String key = id.getText();
            run(() -> resources.deleteResource(user, key));
        });
        actions.add(all);
        actions.add(byName);
        actions.add(byId);
        actions.add(add);
        actions.add(modify);
        actions.add(delete);
        tabs.addTab("资源管理", tab(fields, actions));
    }
    private void reservations(User user) {
        JPanel fields = fields();
        JTextField id = field(fields, "预约记录 ID", ID_FIELD_COLUMNS);
        JComboBox<AuditDecision> decision = comboBox(AuditDecision.class);
        JPanel decisionRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        decisionRow.add(new JLabel("审核决定"));
        decisionRow.add(decision);
        fields.add(decisionRow);
        JTextField reason = field(fields, "驳回原因", REMARK_FIELD_COLUMNS);
        JComboBox<ReserveQueryField> queryField = comboBox(ReserveQueryField.class);
        JPanel queryRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        queryRow.add(new JLabel("查询条件"));
        queryRow.add(queryField);
        fields.add(queryRow);
        JTextField value = field(fields, "查询值", REMARK_FIELD_COLUMNS);
        JPanel actions = actions();
        JButton all = button("全部预约", () -> run(() -> reserves.queryAllReserves(user)));
        JButton pending = button("待审核", () -> run(() -> reserves.queryPendingReserves(user)));
        JButton search = button("条件查询", () -> {
            ReserveQueryField selected = (ReserveQueryField) queryField.getSelectedItem();
            String text = value.getText();
            run(() -> reserves.queryReserves(user, selected, text));
        });
        JButton audit = button("提交审核", () -> {
            String key = id.getText(), rejectReason = reason.getText();
            AuditDecision selected = (AuditDecision) decision.getSelectedItem();
            run(() -> reserves.auditReserve(user, key, selected, rejectReason));
        });
        actions.add(all);
        actions.add(pending);
        actions.add(search);
        actions.add(audit);
        tabs.addTab("预约审核", tab(fields, actions));
    }
    private void logs(User user) {
        JPanel fields = fields();
        JTextField username = field(fields, "查询用户名", WIDE_FIELD_COLUMNS);
        JPanel actions = actions();
        JButton all = button("全部日志", () -> run(() -> logs.queryAllLogs(user)));
        JButton search = button("按用户查询", () -> {
            String value = username.getText();
            run(() -> logs.queryLogsByUsername(user, value));
        });
        actions.add(all);
        actions.add(search);
        tabs.addTab("操作日志", tab(fields, actions));
    }
    private void statistics(User user) {
        JPanel fields = fields();
        JTextField topN = field(fields, "热门资源 TopN", SHORT_FIELD_COLUMNS);
        topN.setText(String.valueOf(DEFAULT_TOP_N));
        JPanel actions = actions();
        JButton resourceStats = button("资源统计", () -> run(() -> reserves.queryResourceStats(user)));
        JButton hot = button("热门资源", () -> {
            int count;
            try {
                count = Integer.parseInt(topN.getText().trim());
            } catch (NumberFormatException error) {
                inputError("TopN 请输入整数。");
                return;
            }
            run(() -> reserves.queryHotResources(user, count));
        });
        JButton users = button("用户统计", () -> run(() -> reserves.queryUserStats(user)));
        JButton summary = button("状态汇总", () -> run(() -> reserves.queryStatusSummary(user)));
        actions.add(resourceStats);
        actions.add(hot);
        actions.add(users);
        actions.add(summary);
        tabs.addTab("预约统计", tab(fields, actions));
    }
}
