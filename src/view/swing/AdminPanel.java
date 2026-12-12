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
    AdminPanel(User user) {
        super("管理员：" + user.getUsername());
        resources(user);
        reservations(user);
        logs(user);
        statistics(user);
    }

    private void resources(User user) {
        JPanel fields = fields();
        JTextField id = field(fields, "资源 ID", 38);
        JTextField name = field(fields, "名称 / 查询关键词", 30);
        JTextField type = field(fields, "类型", 30);
        JTextField location = field(fields, "位置", 30);
        JTextField description = field(fields, "描述", 30);
        JComboBox<ResourceStatus> status = new JComboBox<ResourceStatus>(ResourceStatus.values());
        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusRow.add(new JLabel("修改后的状态"));
        statusRow.add(status);
        fields.add(statusRow);
        JPanel actions = actions();
        JButton all = new JButton("全部资源");
        all.addActionListener(event -> run(() -> new ResourceController().queryAllResources(user)));
        JButton byName = new JButton("按名称查询");
        byName.addActionListener(event -> {
            String value = name.getText();
            run(() -> new ResourceController().queryResourcesByName(user, value));
        });
        JButton byId = new JButton("按 ID 查询");
        byId.addActionListener(event -> {
            String value = id.getText();
            run(() -> new ResourceController().queryResourceById(user, value));
        });
        JButton add = new JButton("新增资源");
        add.addActionListener(event -> {
            String n = name.getText(), t = type.getText(), l = location.getText(), d = description.getText();
            run(() -> new ResourceController().addResource(user, n, t, l, d));
        });
        JButton modify = new JButton("修改资源");
        modify.addActionListener(event -> {
            String key = id.getText(), n = name.getText(), t = type.getText(), l = location.getText();
            ResourceStatus selected = (ResourceStatus) status.getSelectedItem();
            run(() -> new ResourceController().modifyResource(user, key, n, t, l, selected));
        });
        JButton delete = new JButton("删除资源");
        delete.addActionListener(event -> {
            String key = id.getText();
            run(() -> new ResourceController().deleteResource(user, key));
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
        JTextField id = field(fields, "预约记录 ID", 38);
        JComboBox<AuditDecision> decision = new JComboBox<AuditDecision>(AuditDecision.values());
        JPanel decisionRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        decisionRow.add(new JLabel("审核决定"));
        decisionRow.add(decision);
        fields.add(decisionRow);
        JTextField reason = field(fields, "驳回原因", 36);
        JComboBox<ReserveQueryField> queryField =
                new JComboBox<ReserveQueryField>(ReserveQueryField.values());
        JPanel queryRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        queryRow.add(new JLabel("查询条件"));
        queryRow.add(queryField);
        fields.add(queryRow);
        JTextField value = field(fields, "查询值", 36);
        JPanel actions = actions();
        JButton all = new JButton("全部预约");
        all.addActionListener(event -> run(() -> new ReserveController().queryAllReserves(user)));
        JButton pending = new JButton("待审核");
        pending.addActionListener(event -> run(() -> new ReserveController().queryPendingReserves(user)));
        JButton search = new JButton("条件查询");
        search.addActionListener(event -> {
            ReserveQueryField selected = (ReserveQueryField) queryField.getSelectedItem();
            String text = value.getText();
            run(() -> new ReserveController().queryReserves(user, selected, text));
        });
        JButton audit = new JButton("提交审核");
        audit.addActionListener(event -> {
            String key = id.getText(), rejectReason = reason.getText();
            AuditDecision selected = (AuditDecision) decision.getSelectedItem();
            run(() -> new ReserveController().auditReserve(user, key, selected, rejectReason));
        });
        actions.add(all);
        actions.add(pending);
        actions.add(search);
        actions.add(audit);
        tabs.addTab("预约审核", tab(fields, actions));
    }

    private void logs(User user) {
        JPanel fields = fields();
        JTextField username = field(fields, "查询用户名", 30);
        JPanel actions = actions();
        JButton all = new JButton("全部日志");
        all.addActionListener(event -> run(() -> new OperationLogController().queryAllLogs(user)));
        JButton search = new JButton("按用户查询");
        search.addActionListener(event -> {
            String value = username.getText();
            run(() -> new OperationLogController().queryLogsByUsername(user, value));
        });
        actions.add(all);
        actions.add(search);
        tabs.addTab("操作日志", tab(fields, actions));
    }

    private void statistics(User user) {
        JPanel fields = fields();
        JTextField topN = field(fields, "热门资源 TopN", 8);
        topN.setText("5");
        JPanel actions = actions();
        JButton resources = new JButton("资源统计");
        resources.addActionListener(event -> run(() -> new ReserveController().queryResourceStats(user)));
        JButton hot = new JButton("热门资源");
        hot.addActionListener(event -> {
            int count;
            try {
                count = Integer.parseInt(topN.getText().trim());
            } catch (NumberFormatException error) {
                inputError("TopN 请输入整数。");
                return;
            }
            run(() -> new ReserveController().queryHotResources(user, count));
        });
        JButton users = new JButton("用户统计");
        users.addActionListener(event -> run(() -> new ReserveController().queryUserStats(user)));
        JButton summary = new JButton("状态汇总");
        summary.addActionListener(event -> run(() -> new ReserveController().queryStatusSummary(user)));
        actions.add(resources);
        actions.add(hot);
        actions.add(users);
        actions.add(summary);
        tabs.addTab("预约统计", tab(fields, actions));
    }
}
