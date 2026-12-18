package view.swing;

import controller.ReserveController;
import entity.ReserveRecord;
import enums.AuditDecision;
import enums.ReserveQueryField;
import enums.ReserveStatus;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.List;

import static view.swing.CampusStyle.*;
import static view.swing.CampusTable.*;

final class BookingView extends JPanel {
    private final CampusWindow window;
    private final ReserveController reserves = new ReserveController();
    private final CampusTable table = new CampusTable();
    private final List<ReserveRecord> records = new ArrayList<>();
    private final JPanel detail = card();
    private boolean pendingOnly;
    private final JButton pending = link("待审核", this::load);
    private final JButton all = link("全部预约", this::allRecords);
    private final JComboBox<String> mode = choices("申请人", "资源 ID", "预约状态");
    private final JTextField value = field("输入用户名");
    private final JComboBox<String> states = choices("待审核", "已通过", "已驳回", "已取消");
    private final JLabel noRows = label("暂无预约记录", 16, false);

    BookingView(CampusWindow window) {
        super(new BorderLayout());
        this.window = window;
        setOpaque(false);
        JPanel left = card();
        if (window.admin) left.add(filters(), BorderLayout.NORTH);
        table.setRowHeight(68);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) showDetails();
        });
        table.setLayout(new BorderLayout());
        noRows.setForeground(MUTED);
        noRows.setHorizontalAlignment(SwingConstants.CENTER);
        table.add(noRows);
        left.add(scroll(table));
        add(CampusWindow.split(left, detail));
    }

    private JPanel filters() {
        JPanel p = panel(new BorderLayout(0, 13));
        p.add(row(pending, all), BorderLayout.NORTH);
        JPanel search = panel(new BorderLayout(10, 0));
        search.add(mode, BorderLayout.WEST);
        search.add(value);
        search.add(button("查询", this::query), BorderLayout.EAST);
        mode.addActionListener(event -> {
            search.remove(value);
            search.remove(states);
            value.setText("");
            value.getAccessibleContext().setAccessibleName(mode.getSelectedIndex() == 1 ? "输入资源 ID" : "输入用户名");
            value.setToolTipText(value.getAccessibleContext().getAccessibleName());
            search.add(mode.getSelectedIndex() == 2 ? states : value);
            search.revalidate();
            search.repaint();
        });
        value.addActionListener(event -> query());
        p.add(search);
        return p;
    }

    void load() {
        pendingOnly = window.admin;
        mode.setSelectedIndex(0);
        value.setText("");
        CampusWindow.mark(pending, true);
        CampusWindow.mark(all, false);
        window.run(() -> window.admin ? reserves.queryPendingReserves(window.user)
                : reserves.queryMyReserves(window.user), this::rows);
    }

    private void allRecords() {
        pendingOnly = false;
        value.setText("");
        CampusWindow.mark(pending, false);
        CampusWindow.mark(all, true);
        window.run(() -> reserves.queryAllReserves(window.user), this::rows);
    }

    private void query() {
        pendingOnly = false;
        int index = mode.getSelectedIndex();
        ReserveQueryField field = index == 0 ? ReserveQueryField.APPLICANT
                : index == 1 ? ReserveQueryField.RESOURCE_ID : ReserveQueryField.STATUS;
        String text = index == 2 ? ReserveStatus.values()[states.getSelectedIndex()].name() : value.getText();
        CampusWindow.mark(pending, false);
        CampusWindow.mark(all, false);
        window.run(() -> reserves.queryReserves(window.user, field, text), this::rows);
    }

    private void rows(Object result) {
        table.clearSelection();
        records.clear();
        table.columns(window.admin ? "申请人" : "记录 ID", "资源 ID", "预约时间", "状态");
        table.getColumnModel().getColumn(2).setPreferredWidth(128);
        for (Object item : (List<?>) result) {
            ReserveRecord record = (ReserveRecord) item;
            records.add(record);
            String from = date(record.getReserveStartTime()), to = date(record.getReserveEndTime());
            String time = from.substring(0, 10).equals(to.substring(0, 10))
                    ? from.substring(0, 10) + "\n" + from.substring(11) + " – " + to.substring(11)
                    : from + "\n" + to;
            table.append(window.admin ? record.getApplicantUsername() : shortId(record.getRecordId()),
                    shortId(record.getResourceId()), time, record.getStatus());
        }
        noRows.setVisible(records.isEmpty());
        if (records.isEmpty()) showDetails();
        else table.setRowSelectionInterval(0, 0);
    }

    private void showDetails() {
        detail.removeAll();
        int index = table.getSelectedRow();
        if (index < 0) {
            detail.add(label("请选择预约记录", 18, true), BorderLayout.NORTH);
        } else {
            ReserveRecord record = records.get(index);
            JPanel form = stack();
            JPanel title = panel(new BorderLayout(), label(window.admin ? "审核详情" : "预约详情", 23, true));
            title.add(badge(record.getStatus()), BorderLayout.EAST);
            line(form, title, 33, 0);
            info(form, "申请人", record.getApplicantUsername(), false);
            info(form, "资源 ID", record.getResourceId(), true);
            info(form, "记录 ID", record.getRecordId(), true);
            String from = date(record.getReserveStartTime()), to = date(record.getReserveEndTime());
            if (from.substring(0, 10).equals(to.substring(0, 10))) {
                info(form, "预约日期", from.substring(0, 10), false);
                info(form, "预约时段", from.substring(11) + " – " + to.substring(11), false);
            } else {
                info(form, "开始时间", from, false);
                info(form, "结束时间", to, false);
            }
            info(form, "备注", record.getRemark(), false);
            line(form, separator(), 1, 13);
            if (window.admin && record.getStatus() == ReserveStatus.PENDING) {
                audit(form, record);
            } else {
                info(form, "申请时间", date(record.getApplyTime()), false);
                info(form, "审核时间", date(record.getAuditTime()), false);
                info(form, "驳回原因", record.getRejectReason(), false);
                if (!window.admin && record.getStatus().canTransitionTo(ReserveStatus.CANCEL)) {
                    detail.add(button("取消预约", () -> window.run(
                            () -> reserves.cancelReserve(window.user, record.getRecordId()),
                            result -> update(record, (ReserveRecord) result))), BorderLayout.SOUTH);
                }
            }
            detail.add(scroll(form));
        }
        detail.revalidate();
        detail.repaint();
    }

    private void info(JPanel form, String key, String value, boolean copy) {
        JLabel caption = label(key, 16, false);
        caption.setForeground(MUTED);
        caption.setPreferredSize(new Dimension(105, 28));
        JLabel text = label(value == null || value.isEmpty() ? "—" : copy ? shortId(value) : value, 16, false);
        text.setToolTipText(value);
        JPanel p = panel(new BorderLayout(), text);
        p.add(caption, BorderLayout.WEST);
        if (copy) {
            JButton button = link("复制", () -> {
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(value), null);
                window.message(key + " 已复制", false);
            });
            button.setFont(font(13, false));
            p.add(button, BorderLayout.EAST);
        }
        line(form, p, 30, 7);
    }

    private void audit(JPanel form, ReserveRecord record) {
        JRadioButton approve = new JRadioButton("通过", true), reject = new JRadioButton("驳回");
        ButtonGroup group = new ButtonGroup();
        for (JRadioButton button : new JRadioButton[]{approve, reject}) {
            button.setOpaque(false);
            button.setForeground(INK);
            button.setFont(font(16, false));
            group.add(button);
        }
        line(form, row(label("审核决定", 16, false), approve, reject), 32, 14);
        line(form, label("驳回原因", 16, false), 26, 9);
        JTextArea reason = area("驳回原因");
        window.clearErrorOnEdit(reason);
        line(form, scroll(reason), 68, 5);
        detail.add(primary("提交审核", () -> {
            AuditDecision decision = approve.isSelected() ? AuditDecision.APPROVE : AuditDecision.REJECT;
            String text = reason.getText();
            window.run(() -> reserves.auditReserve(window.user, record.getRecordId(), decision, text),
                    result -> update(record, (ReserveRecord) result));
        }), BorderLayout.SOUTH);
    }

    private void update(ReserveRecord old, ReserveRecord result) {
        int i = records.indexOf(old);
        if (pendingOnly) {
            records.remove(i);
            ((javax.swing.table.DefaultTableModel) table.getModel()).removeRow(i);
            noRows.setVisible(records.isEmpty());
            if (!records.isEmpty()) {
                int next = Math.min(i, records.size() - 1);
                table.setRowSelectionInterval(next, next);
            }
        } else {
            records.set(i, result);
            table.setValueAt(result.getStatus(), i, 3);
        }
        showDetails();
    }
}
