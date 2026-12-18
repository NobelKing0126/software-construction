package view.swing;

import controller.OperationLogController;
import controller.ReserveController;
import entity.OperationLogRecord;
import entity.ResourceStatDTO;
import entity.UserReserveStatDTO;
import enums.ReserveStatus;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;

import static view.swing.CampusStyle.*;
import static view.swing.CampusTable.*;

final class ReportsView extends JPanel {
    private final CampusWindow window;
    private final boolean statistics;
    private final ReserveController reserves = new ReserveController();
    private final OperationLogController logs = new OperationLogController();
    private final CampusTable table = new CampusTable();
    private final JTextField username = field("查询用户名");
    private final JTextField count = field("TopN");
    private final JPanel body = panel(new BorderLayout());

    ReportsView(CampusWindow window, boolean statistics) {
        super(new BorderLayout());
        this.window = window;
        this.statistics = statistics;
        setOpaque(false);
        JPanel card = card();
        if (statistics) {
            count.setText("5");
            count.setPreferredSize(new Dimension(70, 38));
            count.addActionListener(event -> hot());
            card.add(row(button("状态汇总", this::load), button("资源统计", () ->
                            window.run(() -> reserves.queryResourceStats(window.user), this::resources)),
                    button("用户统计", () -> window.run(() -> reserves.queryUserStats(window.user), this::users)),
                    label("热门资源 TopN", 15, false), count, button("热门资源", this::hot)), BorderLayout.NORTH);
        } else {
            username.setPreferredSize(new Dimension(300, 38));
            username.addActionListener(event -> search());
            card.add(row(button("全部日志", this::load), username, button("按用户查询", this::search)),
                    BorderLayout.NORTH);
        }
        card.add(body);
        add(card);
    }

    void load() {
        if (statistics) window.run(() -> reserves.queryStatusSummary(window.user), this::summary);
        else {
            username.setText("");
            window.run(() -> logs.queryAllLogs(window.user), this::logs);
        }
    }

    private void search() {
        String text = username.getText();
        window.run(() -> logs.queryLogsByUsername(window.user, text), this::logs);
    }

    private void hot() {
        try {
            int n = Integer.parseInt(count.getText().trim());
            window.run(() -> reserves.queryHotResources(window.user, n), this::resources);
        } catch (NumberFormatException error) {
            window.message("TopN 请输入整数。", true);
        }
    }

    private void columns(String... names) {
        table.columns(names);
        body.removeAll();
        body.add(scroll(table));
        body.revalidate();
        body.repaint();
    }

    private void logs(Object result) {
        columns("操作时间", "用户名", "操作", "结果");
        table.getColumnModel().getColumn(3).setPreferredWidth(180);
        for (Object item : (List<?>) result) {
            OperationLogRecord log = (OperationLogRecord) item;
            table.append(date(log.getOperateTime()), log.getUsername(), log.getOperationDesc(), logMessage(log));
        }
    }

    private String logMessage(OperationLogRecord log) {
        String result = log.getResultInfo();
        if (result == null || !result.startsWith("Result{")) return result;
        int start = result.lastIndexOf(", msg='");
        int end = result.lastIndexOf("', success=");
        return start >= 0 && end > start + 7 ? result.substring(start + 7, end) : result;
    }

    private void resources(Object result) {
        columns("资源 ID", "资源名称", "预约次数", "通过", "驳回", "取消", "通过率");
        for (Object item : (List<?>) result) {
            ResourceStatDTO stat = (ResourceStatDTO) item;
            table.append(stat.getResourceId(), stat.getResourceName(), stat.getTotalApplyCount(),
                    stat.getPassCount(), stat.getRejectCount(), stat.getCancelCount(),
                    String.format("%.1f%%", stat.getPassRate() * 100));
        }
    }

    private void users(Object result) {
        columns("用户名", "预约次数", "通过", "驳回");
        for (Object item : (List<?>) result) {
            UserReserveStatDTO stat = (UserReserveStatDTO) item;
            table.append(stat.getApplicantUsername(), stat.getTotalApplyCount(), stat.getPassCount(), stat.getRejectCount());
        }
    }

    private void summary(Object result) {
        Map<?, ?> counts = (Map<?, ?>) result;
        JPanel chart = panel(new GridLayout(4, 1, 0, 14));
        long max = 1;
        for (Object value : counts.values()) max = Math.max(max, (Long) value);
        for (ReserveStatus state : ReserveStatus.values()) {
            long value = (Long) counts.get(state);
            JPanel bar = card();
            JLabel badge = badge(state);
            bar.add(panel(new GridBagLayout(), badge), BorderLayout.WEST);
            JProgressBar meter = new JProgressBar(0, 1000);
            meter.setValue((int) (value * 1000.0 / max));
            meter.setForeground(badge.getForeground());
            meter.setBackground(BG);
            meter.setBorderPainted(false);
            meter.setPreferredSize(new Dimension(0, 18));
            JPanel center = panel(new GridLayout(3, 1), new JLabel(), meter, new JLabel());
            center.setBorder(BorderFactory.createEmptyBorder(0, 25, 0, 25));
            bar.add(center);
            bar.add(label(String.valueOf(value), 26, true), BorderLayout.EAST);
            chart.add(bar);
        }
        body.removeAll();
        body.add(chart);
        body.revalidate();
        body.repaint();
    }
}
